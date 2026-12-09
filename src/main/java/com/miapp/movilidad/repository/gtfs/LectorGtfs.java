package com.miapp.movilidad.repository.gtfs;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;
import static com.miapp.movilidad.repository.gtfs.TablaGtfs.campo;

final class LectorGtfs {
    private static final List<String> DIAS = List.of(
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday");

    LineaGtfs leer(Path archivo, RedGtfs red, String codigo) throws IOException {
        Set<String> rutas;
        Map<String, ParadaGtfs> paradas;
        List<ExpedicionGtfs> expediciones;

        paradas = Map.of();
        expediciones = List.of();
        try (ZipFile zip = new ZipFile(archivo.toFile())) {
            rutas = leerRutas(zip, codigo);
            if (!rutas.isEmpty()) {
                expediciones = leerExpediciones(zip, rutas);
                paradas = leerParadas(zip);
            }
        }
        return new LineaGtfs(red, paradas, expediciones);
    }

    private Set<String> leerRutas(ZipFile zip, String codigo) throws IOException {
        Set<String> rutas;

        rutas = new HashSet<>();
        TablaGtfs.leer(zip, "routes.txt", true, (c, f) -> {
            if (codigo.equals(RepositorioGtfs.normalizar(campo(c, f, "route_short_name")))) {
                rutas.add(campo(c, f, "route_id"));
            }
        });
        return rutas;
    }

    private Map<String, ParadaGtfs> leerParadas(ZipFile zip) throws IOException {
        Map<String, ParadaGtfs> paradas;

        paradas = new HashMap<>();
        TablaGtfs.leer(zip, "stops.txt", true, (c, f) -> guardarParada(paradas, c, f));
        return paradas;
    }

    private void guardarParada(Map<String, ParadaGtfs> paradas, Map<String, Integer> c, String[] f) {
        String id;
        String latitud;
        String longitud;

        id = campo(c, f, "stop_id");
        latitud = campo(c, f, "stop_lat");
        longitud = campo(c, f, "stop_lon");
        if (!id.isEmpty() && !latitud.isEmpty() && !longitud.isEmpty()) {
            paradas.put(id, new ParadaGtfs(id, campo(c, f, "stop_name"),
                    Double.parseDouble(latitud), Double.parseDouble(longitud)));
        }
    }

    private List<ExpedicionGtfs> leerExpediciones(ZipFile zip, Set<String> rutas) throws IOException {
        Map<String, Borrador> borradores;
        Map<String, ServicioGtfs> servicios;
        List<ExpedicionGtfs> expediciones;
        ServicioGtfs servicio;

        borradores = new HashMap<>();
        TablaGtfs.leer(zip, "trips.txt", true, (c, f) -> {
            if (rutas.contains(campo(c, f, "route_id"))) {
                borradores.put(campo(c, f, "trip_id"),
                        new Borrador(campo(c, f, "route_id"), campo(c, f, "service_id"), campo(c, f, "trip_headsign")));
            }
        });
        TablaGtfs.leer(zip, "stop_times.txt", true, (c, f) -> guardarPaso(borradores, c, f));
        TablaGtfs.leer(zip, "frequencies.txt", false, (c, f) -> guardarFrecuencia(borradores, c, f));
        servicios = leerServicios(zip, borradores);
        expediciones = new ArrayList<>();
        for (Map.Entry<String, Borrador> entrada : borradores.entrySet()) {
            servicio = servicios.get(entrada.getValue().servicio);
            if (servicio != null && entrada.getValue().pasos.size() > 1) {
                entrada.getValue().pasos.sort(Comparator.comparingInt(PasoGtfs::getOrden));
                expediciones.add(new ExpedicionGtfs(entrada.getKey(), entrada.getValue().ruta, entrada.getValue().destino,
                        servicio, entrada.getValue().pasos, entrada.getValue().frecuencias));
            }
        }
        return expediciones;
    }

    private void guardarPaso(Map<String, Borrador> borradores, Map<String, Integer> c, String[] f) {
        Borrador viaje;
        int llegada;
        int salida;

        viaje = borradores.get(campo(c, f, "trip_id"));
        if (viaje != null) {
            llegada = segundos(campo(c, f, "arrival_time"));
            salida = segundos(campo(c, f, "departure_time"));
            viaje.pasos.add(new PasoGtfs(campo(c, f, "stop_id"), llegada, salida,
                    Integer.parseInt(campo(c, f, "stop_sequence")), !"1".equals(campo(c, f, "pickup_type")),
                    !"1".equals(campo(c, f, "drop_off_type"))));
        }
    }

    private void guardarFrecuencia(Map<String, Borrador> borradores, Map<String, Integer> c, String[] f) {
        Borrador viaje;
        int intervalo;

        viaje = borradores.get(campo(c, f, "trip_id"));
        if (viaje != null) {
            intervalo = Integer.parseInt(campo(c, f, "headway_secs"));
            if (intervalo > 0) {
                viaje.frecuencias.add(new FrecuenciaGtfs(segundos(campo(c, f, "start_time")),
                        segundos(campo(c, f, "end_time")), intervalo, "1".equals(campo(c, f, "exact_times"))));
            }
        }
    }

    private Map<String, ServicioGtfs> leerServicios(ZipFile zip, Map<String, Borrador> borradores) throws IOException {
        Map<String, Map<LocalDate, Boolean>> excepciones;
        Map<String, ServicioGtfs> servicios;
        Set<String> seleccionados;
        Map<LocalDate, Boolean> fechas;

        seleccionados = new HashSet<>();
        for (Borrador borrador : borradores.values()) {
            seleccionados.add(borrador.servicio);
        }
        excepciones = new HashMap<>();
        servicios = new HashMap<>();
        TablaGtfs.leer(zip, "calendar_dates.txt", false, (c, f) -> {
            String id = campo(c, f, "service_id");
            String tipo = campo(c, f, "exception_type");
            if (seleccionados.contains(id) && ("1".equals(tipo) || "2".equals(tipo))) {
                excepciones.computeIfAbsent(id, clave -> new HashMap<>())
                        .put(fecha(campo(c, f, "date")), "1".equals(tipo));
            }
        });
        TablaGtfs.leer(zip, "calendar.txt", false, (c, f) -> {
            String id = campo(c, f, "service_id");
            if (seleccionados.contains(id)) {
                servicios.put(id, new ServicioGtfs(fecha(campo(c, f, "start_date")),
                        fecha(campo(c, f, "end_date")), mascara(c, f), excepciones.getOrDefault(id, Map.of())));
            }
        });
        for (String id : excepciones.keySet()) {
            fechas = excepciones.get(id);
            servicios.putIfAbsent(id, new ServicioGtfs(null, null, 0, fechas));
        }
        return servicios;
    }

    private int mascara(Map<String, Integer> columnas, String[] valores) {
        int mascara;
        int indice;

        mascara = 0;
        for (indice = 0; indice < DIAS.size(); indice++) {
            if ("1".equals(campo(columnas, valores, DIAS.get(indice)))) {
                mascara |= 1 << indice;
            }
        }
        return mascara;
    }

    private LocalDate fecha(String fecha) {
        return LocalDate.parse(fecha, DateTimeFormatter.BASIC_ISO_DATE);
    }

    private int segundos(String hora) {
        int resultado;
        String[] partes;

        resultado = -1;
        if (!hora.isEmpty()) {
            partes = hora.split(":");
            if (partes.length != 3) {
                throw new IllegalArgumentException("Hora GTFS incompleta.");
            }
            resultado = Integer.parseInt(partes[0]) * 3600 + Integer.parseInt(partes[1]) * 60
                    + Integer.parseInt(partes[2]);
        }
        return resultado;
    }

    private static final class Borrador {
        private final String ruta;
        private final String servicio;
        private final String destino;
        private final List<PasoGtfs> pasos = new ArrayList<>();
        private final List<FrecuenciaGtfs> frecuencias = new ArrayList<>();

        private Borrador(String ruta, String servicio, String destino) {
            this.ruta = ruta;
            this.servicio = servicio;
            this.destino = destino;
        }
    }
}
