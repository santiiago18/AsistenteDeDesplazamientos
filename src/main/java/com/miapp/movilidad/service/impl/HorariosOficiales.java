package com.miapp.movilidad.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import com.miapp.movilidad.model.LineaTransporte;
import com.miapp.movilidad.model.TramoTrayecto;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.repository.gtfs.ExpedicionGtfs;
import com.miapp.movilidad.repository.gtfs.FrecuenciaGtfs;
import com.miapp.movilidad.repository.gtfs.LineaGtfs;
import com.miapp.movilidad.repository.gtfs.ParadaGtfs;
import com.miapp.movilidad.repository.gtfs.PasoGtfs;
import com.miapp.movilidad.repository.gtfs.RedGtfs;
import com.miapp.movilidad.repository.gtfs.RepositorioGtfs;

@Service
class HorariosOficiales {
    private static final double RADIO_METROS = 1000;
    private static final double METROS_POR_MINUTO = 75;

    private final RepositorioGtfs repositorio;
    private final IncidenciasRenfeService incidencias;

    HorariosOficiales(RepositorioGtfs repositorio, IncidenciasRenfeService incidencias) {
        this.repositorio = repositorio;
        this.incidencias = incidencias;
    }

    List<List<ConexionPublicada>> preparar(Trayecto trayecto, LocalDate fecha) {
        List<List<ConexionPublicada>> horarios;
        List<TramoTrayecto> tramos;
        TramoTrayecto tramo;
        TramoTrayecto siguiente;
        Double inicioLat;
        Double inicioLon;
        Double finLat;
        Double finLon;
        int indice;

        horarios = new ArrayList<>();
        tramos = trayecto.getTramos();
        for (indice = 0; indice < tramos.size(); indice++) {
            tramo = tramos.get(indice);
            inicioLat = tramo.getParadaLat();
            inicioLon = tramo.getParadaLon();
            if (inicioLat == null && indice == 0) {
                inicioLat = trayecto.getOrigenLat();
                inicioLon = trayecto.getOrigenLon();
            }
            if (indice == tramos.size() - 1) {
                finLat = trayecto.getDestinoLat();
                finLon = trayecto.getDestinoLon();
            } else {
                siguiente = tramos.get(indice + 1);
                finLat = siguiente.getParadaLat();
                finLon = siguiente.getParadaLon();
            }
            horarios.add(consultar(tramo, fecha, inicioLat, inicioLon, finLat, finLon));
        }
        return horarios;
    }

    private List<ConexionPublicada> consultar(TramoTrayecto tramo, LocalDate fecha,
                    Double inicioLat, Double inicioLon, Double finLat, Double finLon) {
        List<ConexionPublicada> conexiones;
        List<RedGtfs> redes;
        LineaGtfs linea;
        RedGtfs red;

        conexiones = new ArrayList<>();
        if (inicioLat != null && inicioLon != null && finLat != null && finLon != null) {
            redes = elegirRedes(tramo.getLineaTransporte());
            for (int indice = 0; indice < redes.size(); indice++) {
                red = redes.get(indice);
                linea = repositorio.buscar(red, tramo.getLineaTransporte().getCodigo());
                if (linea != null && !linea.getExpediciones().isEmpty()) {
                    agregarConexiones(conexiones, linea, tramo, fecha, inicioLat, inicioLon, finLat, finLon);
                }
            }
        }
        return conexiones;
    }

    private List<RedGtfs> elegirRedes(LineaTransporte linea) {
        List<RedGtfs> redes;
        String codigo;

        codigo = linea.getCodigo().strip().toUpperCase(java.util.Locale.ROOT);
        switch (linea.getTipo()) {
            case "METRO" -> {
                if (codigo.startsWith("ML")) {
                    redes = List.of(RedGtfs.LIGERO);
                } else {
                    redes = List.of(RedGtfs.METRO);
                }
            }
            case "CERCANIAS" -> redes = List.of(RedGtfs.CERCANIAS);
            case "AUTOBUS" -> redes = List.of(RedGtfs.INTERURBANO, RedGtfs.EMT, RedGtfs.URBANO);
            default -> redes = List.of();
        }
        return redes;
    }

    private void agregarConexiones(List<ConexionPublicada> resultado, LineaGtfs linea, TramoTrayecto tramo,
                    LocalDate fecha, double inicioLat, double inicioLon, double finLat, double finLon) {
        Map<String, Double> origenes;
        Map<String, Double> destinos;
        PaseGtfs pase;
        LocalDate dia;
        int delta;

        origenes = paradasCercanas(linea.getParadas(), inicioLat, inicioLon);
        destinos = paradasCercanas(linea.getParadas(), finLat, finLon);
        if (!origenes.isEmpty() && !destinos.isEmpty()) {
            for (ExpedicionGtfs expedicion : linea.getExpediciones()) {
                pase = buscarPase(expedicion.getPasos(), origenes, destinos);
                if (pase != null) {
                    for (delta = -1; delta <= 1; delta++) {
                        dia = fecha.plusDays(delta);
                        if (expedicion.getServicio().circula(dia)) {
                            agregarSalidas(resultado, linea, expedicion, pase, tramo.getMinutosTransbordo(), dia);
                        }
                    }
                }
            }
        }
    }

    private Map<String, Double> paradasCercanas(Map<String, ParadaGtfs> paradas, double latitud, double longitud) {
        Map<String, Double> cercanas;
        double distancia;

        cercanas = new HashMap<>();
        for (ParadaGtfs parada : paradas.values()) {
            distancia = distanciaMetros(latitud, longitud, parada);
            if (distancia <= RADIO_METROS) {
                cercanas.put(parada.getId(), distancia);
            }
        }
        return cercanas;
    }

    private double distanciaMetros(double latitud, double longitud, ParadaGtfs parada) {
        double vertical;
        double horizontal;

        vertical = (parada.getLatitud() - latitud) * 111_195;
        horizontal = (parada.getLongitud() - longitud) * 111_195 * Math.cos(Math.toRadians(latitud));
        return Math.hypot(vertical, horizontal);
    }

    private PaseGtfs buscarPase(List<PasoGtfs> pasos, Map<String, Double> origenes, Map<String, Double> destinos) {
        PaseGtfs pase;
        PasoGtfs mejorOrigen;
        double distanciaOrigen;
        double puntuacion;
        Double distancia;
        int indice;
        PasoGtfs paso;

        pase = null;
        mejorOrigen = null;
        distanciaOrigen = Double.MAX_VALUE;
        puntuacion = Double.MAX_VALUE;
        for (indice = 0; indice < pasos.size(); indice++) {
            paso = pasos.get(indice);
            distancia = destinos.get(paso.getParadaId());
            if (mejorOrigen != null && distancia != null && paso.getLlegada() >= mejorOrigen.getSalida()
                    && paso.isPermiteBajar() && distancia + distanciaOrigen < puntuacion) {
                puntuacion = distancia + distanciaOrigen;
                pase = new PaseGtfs(mejorOrigen, paso, distanciaOrigen, distancia);
            }
            distancia = origenes.get(paso.getParadaId());
            if (distancia != null && paso.getSalida() >= 0 && paso.isPermiteSubir() && distancia < distanciaOrigen) {
                mejorOrigen = paso;
                distanciaOrigen = distancia;
            }
        }
        return pase;
    }

    private void agregarSalidas(List<ConexionPublicada> resultado, LineaGtfs linea, ExpedicionGtfs expedicion,
                                PaseGtfs pase, int transbordo, LocalDate dia) {
        LocalDateTime medianoche;
        LocalDateTime embarque;
        boolean cancelado;
        int desplazamiento;

        medianoche = dia.atStartOfDay();
        if (expedicion.getFrecuencias().isEmpty()) {
            embarque = medianoche.plusSeconds(pase.origen.getSalida());
            cancelado = linea.getRed() == RedGtfs.CERCANIAS
                    && incidencias.sinServicio(expedicion.getRuta(), expedicion.getId(), embarque.toLocalDate(), embarque);
            if (!cancelado) {
                resultado.add(crearConexion(linea, expedicion, pase, transbordo, embarque, null, 0, true));
            }
        } else {
            desplazamiento = pase.origen.getSalida() - expedicion.getPasos().get(0).getSalida();
            for (FrecuenciaGtfs frecuencia : expedicion.getFrecuencias()) {
                resultado.add(crearConexion(linea, expedicion, pase, transbordo,
                        medianoche.plusSeconds(frecuencia.getInicio() + desplazamiento),
                        medianoche.plusSeconds(frecuencia.getFin() + desplazamiento),
                        frecuencia.getIntervalo(), frecuencia.isExacta()));
            }
        }
    }

    private ConexionPublicada crearConexion(LineaGtfs linea, ExpedicionGtfs expedicion, PaseGtfs pase,
                    int transbordo, LocalDateTime inicio, LocalDateTime fin, int intervalo, boolean exacta) {
        ParadaGtfs origen;
        ParadaGtfs destino;
        int acceso;
        int salidaAPie;
        int duracion;

        origen = linea.getParadas().get(pase.origen.getParadaId());
        destino = linea.getParadas().get(pase.destino.getParadaId());
        acceso = Math.max(transbordo, (int) Math.ceil(pase.metrosOrigen / METROS_POR_MINUTO));
        salidaAPie = (int) Math.ceil(pase.metrosDestino / METROS_POR_MINUTO);
        duracion = pase.destino.getLlegada() - pase.origen.getSalida();
        return new ConexionPublicada(inicio, fin, intervalo, exacta, duracion, acceso, salidaAPie,
                origen.getNombre(), destino.getNombre(), expedicion.getDestino(),
                linea.getRed().getEtiqueta(), linea.getRed().getFicha());
    }

    private static final class PaseGtfs {
        private final PasoGtfs origen;
        private final PasoGtfs destino;
        private final double metrosOrigen;
        private final double metrosDestino;

        private PaseGtfs(PasoGtfs origen, PasoGtfs destino, double metrosOrigen, double metrosDestino) {
            this.origen = origen;
            this.destino = destino;
            this.metrosOrigen = metrosOrigen;
            this.metrosDestino = metrosDestino;
        }
    }
}
