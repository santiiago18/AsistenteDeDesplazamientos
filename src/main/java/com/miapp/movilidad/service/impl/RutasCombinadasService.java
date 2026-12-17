package com.miapp.movilidad.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.fasterxml.jackson.databind.JsonNode;
import com.miapp.movilidad.dto.BusquedaRutaFormulario;
import com.miapp.movilidad.dto.RutaCombinada;
import com.miapp.movilidad.dto.RutaCombinada.Etapa;
import com.miapp.movilidad.dto.RutaCombinada.Opcion;
import com.miapp.movilidad.dto.RutaCombinada.Coordenada;
import com.miapp.movilidad.dto.RutaCombinada.IndicadorRiesgo;
import com.miapp.movilidad.dto.TraficoDTO;
import com.miapp.movilidad.repository.ClimaApiRepository;
import com.miapp.movilidad.dto.UbicacionTransporte;
import com.miapp.movilidad.repository.gtfs.ActualizacionesRenfeRepository;
import com.miapp.movilidad.repository.gtfs.DatosRed;
import com.miapp.movilidad.repository.gtfs.ParadaGtfs;
import com.miapp.movilidad.repository.gtfs.PasoGtfs;
import com.miapp.movilidad.repository.gtfs.RedGtfs;
import com.miapp.movilidad.repository.gtfs.RedTransporteRepository;
import com.miapp.movilidad.repository.gtfs.ViajeRed;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.ClimaService;
import com.miapp.movilidad.service.TraficoService;
import org.springframework.stereotype.Service;

@Service
public class RutasCombinadasService {
    private static final int HORA = 3600;
    private static final int VENTANA_PREVIA = 4 * HORA;
    private static final int VENTANA_POSTERIOR = 2 * HORA;
    private final RedTransporteRepository red;
    private final ActualizacionesRenfeRepository actualizaciones;
    private final AjustesRenfe ajustes;
    private final BuscadorConexiones buscador;
    private final Clock reloj;
    private final ClimaService clima;
    private final TraficoService trafico;

    public RutasCombinadasService(RedTransporteRepository red, ActualizacionesRenfeRepository actualizaciones,
                                 AjustesRenfe ajustes, BuscadorConexiones buscador, Clock reloj,
                                 ClimaService clima, TraficoService trafico) {
        this.red = red;
        this.actualizaciones = actualizaciones;
        this.ajustes = ajustes;
        this.buscador = buscador;
        this.reloj = reloj;
        this.clima = clima;
        this.trafico = trafico;
    }

    public RutaCombinada buscar(BusquedaRutaFormulario formulario) {
        Contexto contexto;
        List<BuscadorConexiones.Solucion> soluciones;
        BuscadorConexiones.Solucion publicado;
        String aviso;
        String modo;

        modo = normalizarModo(formulario.getModo());
        if ("COCHE".equals(modo)) {
            return buscarEnCoche(formulario);
        }
        contexto = crearContexto(formulario, modo);
        if (formulario.getEnViaje() != null && !formulario.getEnViaje().isBlank()) {
            return seguir(formulario.getEnViaje(), formulario.getBajar(), contexto);
        }
        soluciones = resolverOpciones(contexto.publicados, contexto);
        publicado = soluciones.isEmpty() ? null : soluciones.get(0);
        aviso = "";
        if (!contexto.cambios.isEmpty()) {
            aviso = detectarRiesgo(publicado, contexto.cambios);
            soluciones = resolverOpciones(contexto.actualizados, contexto);
        }
        return presentar(contexto, soluciones, null, aviso);
    }

    private String normalizarModo(String modo) {
        if (modo == null) {
            return "TRANSPORTE";
        }
        String limpio = modo.trim().toUpperCase();
        if ("BUS".equals(limpio) || "COCHE".equals(limpio)) {
            return limpio;
        }
        return "TRANSPORTE";
    }

    private RutaCombinada buscarEnCoche(BusquedaRutaFormulario formulario) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        boolean salidaInmediata = formulario.isSalirAhora();
        LocalDateTime objetivo = salidaInmediata ? ahora : formulario.getLlegada();
        if (objetivo == null || objetivo.isBefore(ahora.toLocalDate().atStartOfDay())
                || objetivo.isAfter(ahora.plusDays(14))) {
            throw new DatoIncorrectoException("llegada", "Elige una fecha entre hoy y los próximos 14 días.");
        }
        UbicacionTransporte origen = validarPunto("origen", formulario.getOrigen(), formulario.getOrigenLat(), formulario.getOrigenLon());
        UbicacionTransporte destino = validarPunto("destino", formulario.getDestino(), formulario.getDestinoLat(), formulario.getDestinoLon());

        TraficoDTO.Resumen resumen = trafico.consultar(origen.latitud(), origen.longitud(),
                destino.latitud(), destino.longitud(), salidaInmediata ? ahora : objetivo.minusMinutes(30));
        Integer duracionCoche = null;
        Integer demora = null;
        boolean estimado = false;
        if (resumen != null) {
            if (resumen.getTravelTimeInSeconds() != null) {
                duracionCoche = Math.max(1, (int) Math.ceil(resumen.getTravelTimeInSeconds() / 60.0));
            }
            if (resumen.getTrafficDelayInSeconds() != null) {
                demora = (int) Math.ceil(Math.max(0, resumen.getTrafficDelayInSeconds()) / 60.0);
            }
        }
        if (duracionCoche == null) {
            double metros = ParadasCercanas.distancia(origen.latitud(), origen.longitud(), destino.latitud(), destino.longitud());
            duracionCoche = Math.max(5, (int) Math.ceil((metros / 1000.0) / 35.0 * 60.0));
            estimado = true;
        }

        LocalDateTime salida = salidaInmediata ? ahora : objetivo.minusMinutes(duracionCoche);
        if (salida.isBefore(ahora) && !salidaInmediata) {
            salida = ahora;
        }
        LocalDateTime llegada = salida.plusMinutes(duracionCoche);
        boolean aTiempo = salidaInmediata || !llegada.isAfter(objetivo);

        ClimaApiRepository.Pronostico pronostico = clima.consultarPronostico(origen.latitud(), origen.longitud(), salida, llegada);
        Integer probabilidad = pronostico != null ? pronostico.probabilidadLluvia() : null;

        List<String> factores = new ArrayList<>();
        int puntos = 0;
        if (estimado) {
            factores.add("Tiempo en coche estimado por distancia (TomTom sin configurar o sin respuesta)");
        } else {
            factores.add("Duración calculada con tráfico de TomTom");
        }
        if (demora != null && demora >= 15) {
            puntos += 2;
            factores.add("Retraso importante por tráfico: +" + demora + " min");
        } else if (demora != null && demora >= 5) {
            puntos++;
            factores.add("Tráfico moderado: +" + demora + " min");
        }
        if (probabilidad != null && probabilidad >= 60) {
            puntos += 2;
            factores.add("Probabilidad de lluvia " + probabilidad + "%");
        }
        String nivel = estimado && probabilidad == null ? "DATOS PARCIALES"
                : puntos >= 4 ? "ALTO" : puntos >= 2 ? "MODERADO" : "BAJO";
        IndicadorRiesgo riesgo = new IndicadorRiesgo(nivel, probabilidad, demora, duracionCoche, trafico.configurado(), List.copyOf(factores));

        String detalle = estimado
                ? String.format("Ruta estimada en coche (%s → %s)", origen.nombre(), destino.nombre())
                : String.format("Ruta por carretera según TomTom%s", demora != null && demora > 0 ? " (+" + demora + " min por tráfico)" : "");
        List<Etapa> etapas = List.of(new Etapa(
                "Conduce hasta " + destino.nombre(),
                detalle,
                salida,
                llegada,
                "Coche",
                null,
                null,
                null,
                !estimado,
                List.of(coordenada(origen), coordenada(destino))));
        Opcion opcion = new Opcion(salida, llegada, etapas, duracionCoche, 0, 0, aTiempo, riesgo);
        String aviso = estimado ? "Estimación en coche por distancia; configura TOMTOM_API_KEY para tráfico real." : "";
        return new RutaCombinada(salida, llegada, etapas, aviso, false, false, aTiempo, List.of(), List.of(opcion));
    }

    private Contexto crearContexto(BusquedaRutaFormulario formulario, String modo) {
        LocalDateTime objetivo;
        LocalDateTime ahora;
        LocalDate fecha;
        UbicacionTransporte origen;
        UbicacionTransporte destino;
        int limite;
        int desde;
        boolean directo;
        boolean salidaInmediata;

        ahora = LocalDateTime.now(reloj);
        salidaInmediata = formulario.isSalirAhora();
        objetivo = formulario.getLlegada();
        if (salidaInmediata) {
            objetivo = ahora;
        }
        if (objetivo == null || objetivo.isBefore(ahora.toLocalDate().atStartOfDay())
                || objetivo.isAfter(ahora.plusDays(14))) {
            throw new DatoIncorrectoException("llegada", "Elige una fecha entre hoy y los próximos 14 días.");
        }
        origen = validarPunto("origen", formulario.getOrigen(), formulario.getOrigenLat(), formulario.getOrigenLon());
        destino = validarPunto("destino", formulario.getDestino(), formulario.getDestinoLat(), formulario.getDestinoLon());
        fecha = objetivo.toLocalDate();
        limite = objetivo.toLocalTime().toSecondOfDay();
        desde = limite - VENTANA_PREVIA;
        directo = fecha.equals(ahora.toLocalDate()) && desde <= ahora.toLocalTime().toSecondOfDay() + HORA;
        if (fecha.equals(ahora.toLocalDate())) {
            desde = Math.max(desde, ahora.toLocalTime().toSecondOfDay());
        }
        return cargarRed(fecha, desde, limite, directo, salidaInmediata, origen, destino, modo);
    }

    private UbicacionTransporte validarPunto(String campo, String nombre, Double latitud, Double longitud) {
        if (latitud == null || longitud == null || !Double.isFinite(latitud) || !Double.isFinite(longitud)
                || Math.abs(latitud) > 85 || Math.abs(longitud) > 180) {
            throw new DatoIncorrectoException(campo, "Selecciona un lugar, una dirección o un punto en el mapa.");
        }
        return new UbicacionTransporte(ValidacionDatos.textoObligatorio(campo, nombre, 180), latitud, longitud);
    }

    private Contexto cargarRed(LocalDate fecha, int desde, int limite, boolean directo, boolean salidaInmediata,
                                UbicacionTransporte origen, UbicacionTransporte destino, String modo) {
        List<ViajeRuta> publicados;
        List<ViajeRuta> actualizados;
        List<ParadaRuta> paradas;
        List<String> redesSinHorarios;
        Map<RedGtfs, DatosRed> horarios;
        Map<String, ViajeRuta> cambios;
        Map<String, JsonNode> novedades;
        DatosRed datos;
        boolean calendarioMetroExtrapolado;
        int inicioBloque;
        int finBloque;
        int hasta;

        publicados = new ArrayList<>();
        actualizados = new ArrayList<>();
        paradas = new ArrayList<>();
        redesSinHorarios = new ArrayList<>();
        horarios = new EnumMap<>(RedGtfs.class);
        cambios = new HashMap<>();
        calendarioMetroExtrapolado = false;
        hasta = Math.max(desde, limite) + (salidaInmediata ? VENTANA_PREVIA : VENTANA_POSTERIOR);
        inicioBloque = Math.floorDiv(Math.max(desde, limite - VENTANA_PREVIA), HORA) * HORA;
        finBloque = Math.floorDiv(hasta, HORA) * HORA + HORA;
        for (DatosRed disponible : red.consultar(fecha, inicioBloque - HORA, finBloque)) {
            horarios.put(disponible.red(), disponible);
            if (disponible.calendarioFrecuenciasExtrapolado()) {
                calendarioMetroExtrapolado = true;
            }
        }
        novedades = directo && horarios.containsKey(RedGtfs.CERCANIAS) ? actualizaciones.consultar() : Map.of();
        for (RedGtfs redGtfs : RedGtfs.values()) {
            if ("BUS".equals(modo) && redGtfs != RedGtfs.EMT && redGtfs != RedGtfs.INTERURBANO && redGtfs != RedGtfs.URBANO) {
                continue;
            }
            datos = horarios.get(redGtfs);
            if (datos == null || datos.viajes().isEmpty()) {
                redesSinHorarios.add(redGtfs.getEtiqueta());
            } else {
                agregarRed(datos, novedades, fecha, paradas, publicados, actualizados, cambios);
            }
        }
        return new Contexto(fecha, desde, limite, hasta, directo, salidaInmediata, origen, destino, new ParadasCercanas(paradas),
                publicados, actualizados, cambios, redesSinHorarios, calendarioMetroExtrapolado);
    }

    private void agregarRed(DatosRed datos, Map<String, JsonNode> novedades, LocalDate fecha,
                            List<ParadaRuta> paradas, List<ViajeRuta> publicados, List<ViajeRuta> actualizados,
                            Map<String, ViajeRuta> cambios) {
        Map<String, ParadaRuta> indice;
        ViajeRuta publicado;
        ViajeRuta actualizado;
        ParadaRuta parada;

        indice = new HashMap<>();
        for (ViajeRed viaje : datos.viajes()) {
            for (PasoGtfs paso : viaje.pasos()) {
                if (!indice.containsKey(paso.getParadaId())) {
                    parada = new ParadaRuta(datos.red(), datos.paradas().get(paso.getParadaId()));
                    indice.put(paso.getParadaId(), parada);
                    paradas.add(parada);
                }
            }
            publicado = ViajeRuta.publicado(viaje, indice);
            actualizado = ajustes.aplicar(publicado, novedades, fecha);
            publicados.add(publicado);
            actualizados.add(actualizado);
            if (actualizado.actualizado()) {
                cambios.put(viaje.clave(), actualizado);
            }
        }
    }

    private List<BuscadorConexiones.Solucion> resolverOpciones(List<ViajeRuta> viajes, Contexto contexto) {
        List<BuscadorConexiones.Solucion> soluciones;
        Set<String> claves;
        BuscadorConexiones.Solucion solucion;
        int maxVehiculos;

        soluciones = new ArrayList<>();
        claves = new HashSet<>();
        for (maxVehiculos = 1; maxVehiculos <= 4; maxVehiculos++) {
            solucion = resolver(viajes, contexto, maxVehiculos);
            if (solucion != null && claves.add(clave(solucion))) {
                soluciones.add(solucion);
            }
        }
        soluciones.sort(Comparator.comparingInt((BuscadorConexiones.Solucion candidato) -> duracionSegundos(contexto, candidato))
                .thenComparingInt(candidato -> candidato.tramos().size()));
        return List.copyOf(soluciones);
    }

    private String clave(BuscadorConexiones.Solucion solucion) {
        StringBuilder clave;

        clave = new StringBuilder();
        for (BuscadorConexiones.Tramo tramo : solucion.tramos()) {
            clave.append(tramo.viaje().horario().clave()).append(':')
                    .append(tramo.subir().getOrden()).append('-').append(tramo.bajar().getOrden()).append('|');
        }
        return clave.toString();
    }

    private BuscadorConexiones.Solucion resolver(List<ViajeRuta> viajes, Contexto contexto, int maxVehiculos) {
        BuscadorConexiones.Solucion solucion;
        List<ParadasCercanas.Cercana> origen;
        List<ParadasCercanas.Cercana> destino;

        origen = accesos(contexto.redPeatonal, contexto.origen);
        destino = accesos(contexto.redPeatonal, contexto.destino);
        solucion = contexto.salidaInmediata ? null
                : buscador.buscar(viajes, contexto.redPeatonal, origen, destino, contexto.limite, maxVehiculos, true);
        if (solucion == null || solucion.momento() < contexto.desde) {
            solucion = buscador.buscar(viajes, contexto.redPeatonal, origen, destino, contexto.desde,
                    maxVehiculos, false);
            if (solucion != null && solucion.momento() > contexto.hasta) {
                solucion = null;
            }
        }
        return solucion;
    }

    private int duracionSegundos(Contexto contexto, BuscadorConexiones.Solucion solucion) {
        BuscadorConexiones.Tramo primero;
        BuscadorConexiones.Tramo ultimo;

        if (solucion.tramos().isEmpty()) {
            return 0;
        }
        primero = solucion.tramos().get(0);
        ultimo = solucion.tramos().get(solucion.tramos().size() - 1);
        return Math.max(0, ultimo.llegada() + caminar(contexto.destino, ultimo.destino())
                - primero.limiteEmbarque() + caminar(contexto.origen, primero.origen()));
    }

    private List<ParadasCercanas.Cercana> accesos(ParadasCercanas redPeatonal, UbicacionTransporte punto) {
        return redPeatonal.buscar(punto.latitud(), punto.longitud(), ParadasCercanas.RADIO_ACCESO);
    }

    private RutaCombinada seguir(String id, Integer orden, Contexto contexto) {
        ViajeRuta viaje;
        PasoGtfs bajada;
        ParadaRuta parada;
        int disponible;
        BuscadorConexiones.Solucion solucion;
        Reanudacion reanudacion;
        String aviso;

        viaje = buscarViaje(id, contexto);
        bajada = buscarBajada(viaje, orden);
        if (viaje == null || bajada == null || viaje.cancelado() || !viaje.permiteBajar(bajada)) {
            return presentar(contexto, List.of(), null,
                    "El vehículo o la parada seleccionada ya no está disponible. Indica dónde estás para recalcular.");
        }
        parada = viaje.paradas().get(bajada.getParadaId());
        disponible = Math.max(viaje.llegada(bajada), contexto.desde);
        reanudacion = new Reanudacion(parada, disponible, viaje, bajada);
        solucion = continuarDesde(reanudacion, contexto, contexto.actualizados);
        aviso = avisoSeguimiento(reanudacion, contexto);
        return presentar(contexto, solucion == null ? List.of() : List.of(solucion), reanudacion, aviso);
    }

    private ViajeRuta buscarViaje(String id, Contexto contexto) {
        ViajeRuta encontrado;

        encontrado = contexto.cambios.get(id);
        if (encontrado == null) {
            for (ViajeRuta viaje : contexto.publicados) {
                if (viaje.horario().clave().equals(id)) {
                    encontrado = viaje;
                    break;
                }
            }
        }
        return encontrado;
    }

    private PasoGtfs buscarBajada(ViajeRuta viaje, Integer orden) {
        if (viaje != null && orden != null) {
            for (PasoGtfs paso : viaje.horario().pasos()) {
                if (paso.getOrden() == orden) {
                    return paso;
                }
            }
        }
        return null;
    }

    private BuscadorConexiones.Solucion continuarDesde(Reanudacion reanudacion, Contexto contexto,
                                                       List<ViajeRuta> viajes) {
        BuscadorConexiones.Solucion opcion;
        UbicacionTransporte punto;
        List<ViajeRuta> siguientes;
        List<ParadasCercanas.Cercana> bajada;
        double metros;
        int llegadaAPie;

        bajada = contexto.redPeatonal.transbordos(reanudacion.parada);
        punto = contexto.destino;
        siguientes = viajes.stream().filter(viaje -> viaje.horario() != reanudacion.viaje.horario()).toList();
        opcion = buscador.buscar(siguientes, contexto.redPeatonal, bajada, accesos(contexto.redPeatonal, punto),
                reanudacion.momento + ParadasCercanas.MARGEN_TRANSBORDO, false);
        metros = ParadasCercanas.distancia(reanudacion.parada.datos().getLatitud(),
                reanudacion.parada.datos().getLongitud(), punto.latitud(), punto.longitud());
        llegadaAPie = reanudacion.momento + ParadasCercanas.segundosAPie(metros);
        if (metros <= ParadasCercanas.RADIO_ACCESO && (opcion == null || llegadaAPie <= opcion.momento())) {
            opcion = new BuscadorConexiones.Solucion(List.of(), llegadaAPie);
        }
        return opcion != null && opcion.momento() <= contexto.hasta ? opcion : null;
    }

    private String avisoSeguimiento(Reanudacion actual, Contexto contexto) {
        int publicada;
        BuscadorConexiones.Solucion planPublicado;
        BuscadorConexiones.Tramo enlace;
        ViajeRuta cambiado;
        int nuevaSalida;

        publicada = actual.viaje.horario().llegada(actual.bajada);
        planPublicado = continuarDesde(new Reanudacion(actual.parada, publicada, actual.viaje, actual.bajada),
                contexto, contexto.publicados);
        if (planPublicado != null && !planPublicado.tramos().isEmpty()) {
            enlace = planPublicado.tramos().get(0);
            cambiado = contexto.cambios.getOrDefault(enlace.viaje().horario().clave(), enlace.viaje());
            nuevaSalida = cambiado.limiteEmbarque(enlace.subir());
            if (cambiado.cancelado() || !cambiado.permiteSubir(enlace.subir())
                    || enlaceInviable(actual.momento, actual.parada, nuevaSalida, enlace.origen())) {
                return "El enlace previsto con " + enlace.viaje().horario().linea()
                        + " ya no cuadra. Se ha vuelto a buscar desde tu parada de bajada.";
            }
        }
        return "";
    }

    private String detectarRiesgo(BuscadorConexiones.Solucion publicado, Map<String, ViajeRuta> cambios) {
        BuscadorConexiones.Tramo anterior;
        ViajeRuta previo;
        ViajeRuta actualizado;

        anterior = null;
        previo = null;
        if (publicado != null) {
            for (BuscadorConexiones.Tramo tramo : publicado.tramos()) {
                actualizado = cambios.getOrDefault(tramo.viaje().horario().clave(), tramo.viaje());
                if (actualizado.cancelado() || !actualizado.permiteSubir(tramo.subir())
                        || !actualizado.permiteBajar(tramo.bajar())) {
                    return "Renfe ha publicado una cancelación o un cambio de parada. Se ha vuelto a buscar la ruta.";
                }
                if (anterior != null && enlaceInviable(previo.llegada(anterior.bajar()), anterior.destino(),
                        actualizado.limiteEmbarque(tramo.subir()), tramo.origen())) {
                    return "El enlace previsto con " + tramo.viaje().horario().linea()
                            + " ya no da tiempo según la actualización de Renfe. Se ha vuelto a buscar la ruta.";
                }
                anterior = tramo;
                previo = actualizado;
            }
        }
        return "";
    }

    private boolean enlaceInviable(int llegada, ParadaRuta bajar, int salida, ParadaRuta subir) {
        double metros;

        metros = ParadasCercanas.distancia(bajar.datos().getLatitud(), bajar.datos().getLongitud(),
                subir.datos().getLatitud(), subir.datos().getLongitud());
        return llegada + ParadasCercanas.segundosAPie(metros) + ParadasCercanas.MARGEN_TRANSBORDO > salida;
    }

    private RutaCombinada presentar(Contexto contexto, List<BuscadorConexiones.Solucion> soluciones,
                                    Reanudacion reanudacion, String aviso) {
        List<Opcion> opciones;
        Opcion recomendada;

        if (contexto.calendarioMetroExtrapolado) {
            String avisoMetro = "El calendario GTFS de Metro está vencido; se usan sus frecuencias por día de semana como orientación. Comprueba los avisos oficiales antes del viaje.";
            aviso = aviso == null || aviso.isBlank() ? avisoMetro : avisoMetro + " " + aviso;
        }

        opciones = new ArrayList<>();
        for (BuscadorConexiones.Solucion solucion : soluciones) {
            opciones.add(crearOpcion(contexto, solucion, reanudacion));
        }
        opciones.sort(Comparator.comparingInt(Opcion::duracionMinutos)
                .thenComparingInt(Opcion::transbordos).thenComparingInt(Opcion::caminataMetros));
        if (opciones.isEmpty()) {
            return new RutaCombinada(null, null, List.of(), aviso, reanudacion != null, contexto.directo, false,
                    contexto.redesSinHorarios, List.of());
        }
        recomendada = opciones.get(0);
        return new RutaCombinada(recomendada.salida(), recomendada.llegada(), recomendada.etapas(), aviso,
                reanudacion != null, contexto.directo, recomendada.aTiempo(), contexto.redesSinHorarios,
                List.copyOf(opciones));
    }

    private Opcion crearOpcion(Contexto contexto, BuscadorConexiones.Solucion solucion, Reanudacion reanudacion) {
        List<Etapa> etapas;
        int salida;
        int llegada;
        int vehiculos;
        int metros;
        int duracion;
        IndicadorRiesgo riesgo;

        etapas = new ArrayList<>();
        salida = agregarInicio(etapas, contexto, solucion, reanudacion);
        llegada = agregarEtapas(etapas, solucion, contexto, reanudacion);
        vehiculos = (int) etapas.stream().filter(etapa -> etapa.fuente() != null).count();
        metros = metrosCaminando(contexto, solucion, reanudacion);
        duracion = Math.max(0, (int) Duration.between(hora(contexto, salida), hora(contexto, llegada)).toMinutes());
        riesgo = analizarRiesgo(contexto, etapas, hora(contexto, salida), hora(contexto, llegada),
                Math.max(0, vehiculos - 1), metros);
        return new Opcion(hora(contexto, salida), hora(contexto, llegada), List.copyOf(etapas), duracion,
                Math.max(0, vehiculos - 1), metros, contexto.salidaInmediata || llegada <= contexto.limite, riesgo);
    }

    private IndicadorRiesgo analizarRiesgo(Contexto contexto, List<Etapa> etapas, LocalDateTime salida,
                                            LocalDateTime llegada, int transbordos, int caminataMetros) {
        List<String> factores = new ArrayList<>();
        double lat = (contexto.origen.latitud() + contexto.destino.latitud()) / 2.0;
        double lon = (contexto.origen.longitud() + contexto.destino.longitud()) / 2.0;
        ClimaApiRepository.Pronostico pronostico = clima.consultarPronostico(lat, lon, salida, llegada);
        Integer probabilidad = pronostico == null ? null : pronostico.probabilidadLluvia();
        Integer demora = null;
        Integer duracionCoche = null;
        if (trafico.configurado()) {
            TraficoDTO.Resumen resumen = trafico.consultar(contexto.origen.latitud(), contexto.origen.longitud(),
                    contexto.destino.latitud(), contexto.destino.longitud(), salida);
            if (resumen != null && resumen.getTravelTimeInSeconds() != null) {
                duracionCoche = (int) Math.ceil(Math.max(0, resumen.getTravelTimeInSeconds()) / 60.0);
            }
            if (resumen != null && resumen.getTrafficDelayInSeconds() != null) {
                demora = (int) Math.ceil(Math.max(0, resumen.getTrafficDelayInSeconds()) / 60.0);
            }
        }
        int puntos = 0;
        if (probabilidad != null && probabilidad >= 60) {
            puntos += 2;
            factores.add("Probabilidad de lluvia " + probabilidad + "% durante el trayecto");
        } else if (probabilidad != null && probabilidad >= 35) {
            puntos++;
            factores.add("Posibilidad de lluvia " + probabilidad + "%");
        }
        if (demora != null && demora >= 15) {
            puntos += 2;
            factores.add("TomTom estima " + demora + " min de demora por carretera (referencia)");
        } else if (demora != null && demora >= 5) {
            puntos++;
            factores.add("Tráfico por carretera moderado: " + demora + " min estimados (referencia)");
        }
        if (etapas.stream().anyMatch(etapa -> etapa.accion().startsWith("Embarque orientativo"))) {
            puntos += 2;
            factores.add("Una frecuencia publicada es orientativa, no un horario exacto");
        }
        if (etapas.stream().anyMatch(Etapa::actualizado)) {
            puntos++;
            factores.add("Renfe publica una actualización para un servicio de Cercanías de esta ruta");
        }
        if (contexto.calendarioMetroExtrapolado
                && etapas.stream().anyMatch(etapa -> etapa.fuente() != null && etapa.fuente().contains("Metro"))) {
            puntos += 2;
            factores.add("El calendario de Metro disponible está extrapolado");
        }
        if (transbordos >= 2) {
            puntos++;
            factores.add("La ruta requiere varios transbordos");
        }
        if (etapas.stream().filter(etapa -> etapa.accion().startsWith("Transborda en"))
                .anyMatch(etapa -> Duration.between(etapa.desde(), etapa.hasta()).toMinutes() <= 5)) {
            puntos += 2;
            factores.add("Hay un transbordo con poco margen de tiempo");
        }
        if (caminataMetros >= 1200) {
            puntos++;
            factores.add("La ruta incluye más de 1,2 km a pie");
        }
        if (factores.isEmpty()) factores.add("No se detectan señales relevantes en las fuentes disponibles");
        String nivel = probabilidad == null && duracionCoche == null ? "DATOS PARCIALES"
                : puntos >= 4 ? "ALTO" : puntos >= 2 ? "MODERADO" : "BAJO";
        return new IndicadorRiesgo(nivel, probabilidad, demora, duracionCoche, trafico.configurado(), List.copyOf(factores));
    }

    private int metrosCaminando(Contexto contexto, BuscadorConexiones.Solucion solucion, Reanudacion reanudacion) {
        BuscadorConexiones.Tramo anterior;
        BuscadorConexiones.Tramo tramo;
        double metros;
        int indice;

        metros = 0;
        if (!solucion.tramos().isEmpty() && reanudacion == null) {
            tramo = solucion.tramos().get(0);
            metros += distancia(contexto.origen, tramo.origen());
        } else if (!solucion.tramos().isEmpty()) {
            tramo = solucion.tramos().get(0);
            metros += ParadasCercanas.distancia(reanudacion.parada.datos().getLatitud(),
                    reanudacion.parada.datos().getLongitud(), tramo.origen().datos().getLatitud(),
                    tramo.origen().datos().getLongitud());
        }
        for (indice = 1; indice < solucion.tramos().size(); indice++) {
            anterior = solucion.tramos().get(indice - 1);
            tramo = solucion.tramos().get(indice);
            metros += ParadasCercanas.distancia(anterior.destino().datos().getLatitud(),
                    anterior.destino().datos().getLongitud(), tramo.origen().datos().getLatitud(),
                    tramo.origen().datos().getLongitud());
        }
        if (!solucion.tramos().isEmpty()) {
            tramo = solucion.tramos().get(solucion.tramos().size() - 1);
            metros += distancia(contexto.destino, tramo.destino());
        } else if (reanudacion != null) {
            metros += distancia(contexto.destino, reanudacion.parada);
        }
        return (int) Math.round(metros);
    }

    private int agregarInicio(List<Etapa> etapas, Contexto contexto, BuscadorConexiones.Solucion solucion,
                               Reanudacion reanudacion) {
        BuscadorConexiones.Tramo primero;
        int salida;

        if (reanudacion != null) {
            etapas.add(new Etapa("Baja en " + reanudacion.parada.datos().getNombre(),
                    reanudacion.viaje.horario().linea(), hora(contexto, reanudacion.momento),
                    hora(contexto, reanudacion.momento), reanudacion.viaje.horario().red().getEtiqueta(),
                    fuente(reanudacion.viaje), null, null, reanudacion.viaje.actualizado(),
                    List.of(coordenada(reanudacion.parada))));
            return reanudacion.momento;
        }
        primero = solucion.tramos().get(0);
        salida = primero.limiteEmbarque() - caminar(contexto.origen, primero.origen());
        etapas.add(caminata(contexto, "Ve a " + primero.origen().datos().getNombre(), salida,
                primero.salida(), contexto.origen, ubicacion(primero.origen())));
        return salida;
    }

    private int agregarEtapas(List<Etapa> etapas, BuscadorConexiones.Solucion solucion, Contexto contexto,
                               Reanudacion reanudacion) {
        ParadaRuta previa;
        int momento;
        int llegada;

        previa = reanudacion == null ? null : reanudacion.parada;
        momento = reanudacion == null ? 0 : reanudacion.momento;
        for (BuscadorConexiones.Tramo tramo : solucion.tramos()) {
            if (previa != null) {
                etapas.add(caminata(contexto, "Transborda en " + tramo.origen().datos().getNombre(), momento,
                        tramo.salida(), ubicacion(previa), ubicacion(tramo.origen())));
            }
            etapas.add(vehiculo(contexto, tramo));
            previa = tramo.destino();
            momento = tramo.llegada();
        }
        llegada = momento + caminar(contexto.destino, previa);
        if (previa != null) {
            etapas.add(caminata(contexto, "Llega a " + contexto.destino.nombre(), momento, llegada,
                    ubicacion(previa), contexto.destino));
        }
        return llegada;
    }

    private int caminar(UbicacionTransporte punto, ParadaRuta parada) {
        return ParadasCercanas.segundosAPie(ParadasCercanas.distancia(punto.latitud(), punto.longitud(),
                parada.datos().getLatitud(), parada.datos().getLongitud()));
    }

    private Etapa vehiculo(Contexto contexto, BuscadorConexiones.Tramo tramo) {
        ViajeRuta viaje;
        ViajeRed horario;
        String titulo;
        String detalle;
        boolean seguir;

        viaje = tramo.viaje();
        horario = viaje.horario();
        titulo = horario.orientativo() ? "Embarque orientativo · " : "Coge ";
        detalle = tramo.origen().datos().getNombre() + " → " + tramo.destino().datos().getNombre();
        if (!horario.sentido().isBlank()) {
            detalle += " · dirección " + horario.sentido();
        }
        if (horario.orientativo()) {
            detalle += " · frecuencia publicada: " + (horario.esperaOrientativa() + 59) / 60 + " min";
        }
        seguir = contexto.directo && !horario.orientativo() && tramo.salida() <= contexto.desde + 1800
                && tramo.llegada() >= contexto.desde - 300;
        return new Etapa(titulo + horario.linea(), detalle, hora(contexto, tramo.salida()), hora(contexto, tramo.llegada()),
                horario.red().getEtiqueta(), fuente(viaje), seguir ? horario.clave() : null,
                seguir ? tramo.bajar().getOrden() : null, viaje.actualizado(), coordenadas(tramo));
    }

    private Etapa caminata(Contexto contexto, String titulo, int desde, int hasta,
                           UbicacionTransporte origen, UbicacionTransporte destino) {
        return new Etapa(titulo, "A pie o esperando en la parada", hora(contexto, desde), hora(contexto, hasta),
                null, null, null, null, false, List.of(coordenada(origen), coordenada(destino)));
    }

    private List<Coordenada> coordenadas(BuscadorConexiones.Tramo tramo) {
        List<Coordenada> coordenadas;
        ViajeRuta viaje;
        int desde;
        int hasta;

        coordenadas = new ArrayList<>();
        viaje = tramo.viaje();
        desde = Math.min(tramo.subir().getOrden(), tramo.bajar().getOrden());
        hasta = Math.max(tramo.subir().getOrden(), tramo.bajar().getOrden());
        for (PasoGtfs paso : viaje.horario().pasos()) {
            ParadaRuta parada = viaje.paradas().get(paso.getParadaId());
            if (parada != null && paso.getOrden() >= desde && paso.getOrden() <= hasta) {
                coordenadas.add(coordenada(parada));
            }
        }
        return List.copyOf(coordenadas);
    }

    private Coordenada coordenada(ParadaRuta parada) {
        return new Coordenada(parada.datos().getNombre(), parada.datos().getLatitud(), parada.datos().getLongitud());
    }

    private Coordenada coordenada(UbicacionTransporte punto) {
        return new Coordenada(punto.nombre(), punto.latitud(), punto.longitud());
    }

    private UbicacionTransporte ubicacion(ParadaRuta parada) {
        return new UbicacionTransporte(parada.datos().getNombre(), parada.datos().getLatitud(),
                parada.datos().getLongitud());
    }

    private double distancia(UbicacionTransporte punto, ParadaRuta parada) {
        return ParadasCercanas.distancia(punto.latitud(), punto.longitud(), parada.datos().getLatitud(),
                parada.datos().getLongitud());
    }

    private String fuente(ViajeRuta viaje) {
        return viaje.actualizado() ? ActualizacionesRenfeRepository.FUENTE : viaje.horario().red().getFicha();
    }

    private LocalDateTime hora(Contexto contexto, int segundos) {
        return contexto.fecha.atStartOfDay().plusSeconds(segundos);
    }

    private record Contexto(LocalDate fecha, int desde, int limite, int hasta, boolean directo, boolean salidaInmediata, UbicacionTransporte origen,
                            UbicacionTransporte destino, ParadasCercanas redPeatonal, List<ViajeRuta> publicados,
                            List<ViajeRuta> actualizados, Map<String, ViajeRuta> cambios, List<String> redesSinHorarios,
                            boolean calendarioMetroExtrapolado) {
    }

    private record Reanudacion(ParadaRuta parada, int momento, ViajeRuta viaje, PasoGtfs bajada) {
    }
}
