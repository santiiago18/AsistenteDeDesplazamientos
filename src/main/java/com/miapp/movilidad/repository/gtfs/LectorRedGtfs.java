package com.miapp.movilidad.repository.gtfs;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;
import static com.miapp.movilidad.repository.gtfs.LectorGtfs.segundos;
import static com.miapp.movilidad.repository.gtfs.TablaGtfs.campo;

final class LectorRedGtfs {
    static final int SEGUNDOS_DIA = 86_400;
    private final LectorGtfs tablas = new LectorGtfs();

    DatosRed leer(Path archivo, RedGtfs red, LocalDate fecha, int desde, int hasta,
                  Map<String, ParadaGtfs> paradas) throws IOException {
        Map<String, String> lineas;
        Map<String, Plantilla> plantillas;
        Map<String, ServicioGtfs> servicios;
        Set<String> viajesConFrecuencias;
        List<ViajeRed> viajes;
        boolean calendarioFrecuenciasExtrapolado;

        viajes = new ArrayList<>();
        try (ZipFile zip = new ZipFile(archivo.toFile())) {
            lineas = leerLineas(zip);
            servicios = leerServicios(zip, lineas);
            viajesConFrecuencias = leerViajesConFrecuencias(zip);
            plantillas = leerPlantillas(zip, red, lineas, servicios, viajesConFrecuencias, fecha, desde, hasta);
            if (!plantillas.isEmpty()) {
                TablaGtfs.leer(zip, "frequencies.txt", false, (c, f) -> agregarFrecuencia(plantillas, c, f));
                TablaGtfs.leer(zip, "stop_times.txt", true, (c, f) -> agregarPaso(plantillas, paradas, c, f, desde, hasta));
                for (Plantilla plantilla : plantillas.values()) {
                    if (plantilla.pasos.size() >= 2) {
                        plantilla.pasos.sort(Comparator.comparingInt(PasoGtfs::getOrden));
                        agregarViajes(viajes, plantilla, red, fecha, desde, hasta);
                    }
                }
            }
            calendarioFrecuenciasExtrapolado = red == RedGtfs.METRO && !viajesConFrecuencias.isEmpty()
                    && servicios.values().stream().map(ServicioGtfs::getFin).filter(java.util.Objects::nonNull)
                    .max(LocalDate::compareTo).map(fecha::isAfter).orElse(false);
        }
        return new DatosRed(red, paradas, List.copyOf(viajes), calendarioFrecuenciasExtrapolado);
    }

    Map<String, ParadaGtfs> leerParadas(Path archivo) throws IOException {
        try (ZipFile zip = new ZipFile(archivo.toFile())) {
            return Map.copyOf(tablas.leerParadas(zip));
        }
    }

    List<LineaPublicada> catalogar(Path archivo, RedGtfs red) throws IOException {
        List<LineaPublicada> lineas;

        lineas = new ArrayList<>();
        try (ZipFile zip = new ZipFile(archivo.toFile())) {
            TablaGtfs.leer(zip, "routes.txt", true, (c, f) -> {
                String codigo = campo(c, f, "route_short_name");
                String descripcion = campo(c, f, "route_long_name");
                lineas.add(new LineaPublicada(red, codigo.isBlank() ? campo(c, f, "route_id") : codigo, descripcion));
            });
        }
        return List.copyOf(new java.util.LinkedHashSet<>(lineas));
    }

    private Map<String, String> leerLineas(ZipFile zip) throws IOException {
        Map<String, String> lineas;

        lineas = new HashMap<>();
        TablaGtfs.leer(zip, "routes.txt", true, (columnas, fila) -> {
            String id = campo(columnas, fila, "route_id");
            String codigo = campo(columnas, fila, "route_short_name");
            lineas.put(id, codigo.isBlank() ? campo(columnas, fila, "route_long_name") : codigo);
        });
        return lineas;
    }

    private Map<String, ServicioGtfs> leerServicios(ZipFile zip, Map<String, String> lineas) throws IOException {
        Set<String> servicios;

        servicios = new HashSet<>();
        TablaGtfs.leer(zip, "trips.txt", true, (c, f) -> {
            if (lineas.containsKey(campo(c, f, "route_id"))) {
                servicios.add(campo(c, f, "service_id"));
            }
        });
        return tablas.leerServicios(zip, servicios);
    }

    private Set<String> leerViajesConFrecuencias(ZipFile zip) throws IOException {
        Set<String> ids;

        ids = new HashSet<>();
        TablaGtfs.leer(zip, "frequencies.txt", false,
                (columnas, fila) -> ids.add(campo(columnas, fila, "trip_id")));
        return ids;
    }

    private Map<String, Plantilla> leerPlantillas(ZipFile zip, RedGtfs red, Map<String, String> lineas,
                                                  Map<String, ServicioGtfs> servicios,
                                                  Set<String> viajesConFrecuencias, LocalDate fecha,
                                                  int desde, int hasta) throws IOException {
        Map<String, Plantilla> plantillas;

        plantillas = new HashMap<>();
        TablaGtfs.leer(zip, "trips.txt", true, (c, f) -> {
            String ruta = campo(c, f, "route_id");
            String id = campo(c, f, "trip_id");
            ServicioGtfs servicio = servicios.get(campo(c, f, "service_id"));
            List<Integer> dias = diasActivos(servicio, fecha, desde, hasta,
                    red == RedGtfs.METRO && viajesConFrecuencias.contains(id));
            if (lineas.containsKey(ruta) && !dias.isEmpty()) {
                plantillas.put(id, new Plantilla(id, ruta, lineas.get(ruta), campo(c, f, "trip_headsign"), dias));
            }
        });
        return plantillas;
    }

    private List<Integer> diasActivos(ServicioGtfs servicio, LocalDate fecha, int desde, int hasta,
                                      boolean extrapolarFrecuencias) {
        List<Integer> dias;
        int dia;

        dias = new ArrayList<>();
        if (servicio != null) {
            for (dia = Math.floorDiv(desde, SEGUNDOS_DIA) - 1; dia <= Math.floorDiv(hasta, SEGUNDOS_DIA); dia++) {
                LocalDate fechaServicio = fecha.plusDays(dia);
                if (servicio.circula(fechaServicio) || (extrapolarFrecuencias && servicio.getFin() != null
                        && fechaServicio.isAfter(servicio.getFin())
                        && servicio.circulaPorPatronSemanal(fechaServicio))) {
                    dias.add(dia);
                }
            }
        }
        return dias;
    }

    private void agregarFrecuencia(Map<String, Plantilla> plantillas, Map<String, Integer> c, String[] f) {
        Plantilla plantilla;
        int intervalo;

        plantilla = plantillas.get(campo(c, f, "trip_id"));
        if (plantilla != null) {
            intervalo = Integer.parseInt(campo(c, f, "headway_secs"));
            if (intervalo > 0) {
                plantilla.frecuencias.add(new FrecuenciaGtfs(segundos(campo(c, f, "start_time")),
                        segundos(campo(c, f, "end_time")), intervalo, "1".equals(campo(c, f, "exact_times"))));
            }
        }
    }

    private void agregarPaso(Map<String, Plantilla> plantillas, Map<String, ParadaGtfs> paradas,
                             Map<String, Integer> c, String[] f, int desde, int hasta) {
        Plantilla plantilla;
        ParadaGtfs parada;
        int llegada;
        int salida;

        plantilla = plantillas.get(campo(c, f, "trip_id"));
        if (plantilla != null) {
            parada = paradas.get(campo(c, f, "stop_id"));
            llegada = segundos(campo(c, f, "arrival_time"));
            salida = segundos(campo(c, f, "departure_time"));
            if (parada != null && llegada >= 0 && salida >= llegada
                    && (!plantilla.frecuencias.isEmpty() || dentroVentana(plantilla.dias, llegada, salida, desde, hasta))) {
                plantilla.pasos.add(new PasoGtfs(parada.getId(), llegada, salida,
                        Integer.parseInt(campo(c, f, "stop_sequence")), permite(campo(c, f, "pickup_type")),
                        permite(campo(c, f, "drop_off_type"))));
            }
        }
    }

    private boolean permite(String tipo) {
        return tipo.isEmpty() || "0".equals(tipo);
    }

    private boolean dentroVentana(List<Integer> dias, int llegada, int salida, int desde, int hasta) {
        int ajuste;

        for (int dia : dias) {
            ajuste = dia * SEGUNDOS_DIA;
            if (salida + ajuste >= desde && llegada + ajuste <= hasta) {
                return true;
            }
        }
        return false;
    }

    private void agregarViajes(List<ViajeRed> viajes, Plantilla plantilla, RedGtfs red, LocalDate fecha,
                               int desde, int hasta) {
        List<PasoGtfs> pasos;
        int ajuste;
        int salida;

        pasos = List.copyOf(plantilla.pasos);
        salida = pasos.get(0).getSalida();
        for (int dia : plantilla.dias) {
            ajuste = dia * SEGUNDOS_DIA;
            if (plantilla.frecuencias.isEmpty()) {
                if (salida + ajuste <= hasta && pasos.get(pasos.size() - 1).getLlegada() + ajuste >= desde) {
                    viajes.add(nuevoViaje(plantilla, red, fecha.plusDays(dia), ajuste, 0, pasos));
                }
            } else {
                agregarViajesPorFrecuencia(viajes, plantilla, red, fecha.plusDays(dia), ajuste, desde, hasta, pasos);
            }
        }
    }

    private void agregarViajesPorFrecuencia(List<ViajeRed> viajes, Plantilla plantilla, RedGtfs red, LocalDate fecha,
                                            int ajuste, int desde, int hasta, List<PasoGtfs> pasos) {
        int primeraSalida;
        int duracion;
        int momento;
        int intervalo;

        primeraSalida = pasos.get(0).getSalida();
        duracion = pasos.get(pasos.size() - 1).getLlegada() - primeraSalida;
        for (FrecuenciaGtfs frecuencia : plantilla.frecuencias) {
            intervalo = frecuencia.getIntervalo();
            momento = frecuencia.getInicio();
            if (!frecuencia.isExacta()) {
                momento += intervalo;
            }
            for (; momento < frecuencia.getFin() && ajuste + momento <= hasta; momento += intervalo) {
                if (ajuste + momento + duracion >= desde) {
                    viajes.add(nuevoViaje(plantilla, red, fecha, ajuste + momento - primeraSalida,
                            frecuencia.isExacta() ? 0 : intervalo, pasos));
                }
            }
        }
    }

    private ViajeRed nuevoViaje(Plantilla plantilla, RedGtfs red, LocalDate fecha, int ajuste, int espera,
                                 List<PasoGtfs> pasos) {
        return new ViajeRed(red, plantilla.id, fecha, ajuste, espera, plantilla.linea, plantilla.sentido,
                plantilla.ruta, pasos);
    }

    private static final class Plantilla {
        private final String id;
        private final String ruta;
        private final String linea;
        private final String sentido;
        private final List<Integer> dias;
        private final List<PasoGtfs> pasos = new ArrayList<>();
        private final List<FrecuenciaGtfs> frecuencias = new ArrayList<>();

        private Plantilla(String id, String ruta, String linea, String sentido, List<Integer> dias) {
            this.id = id;
            this.ruta = ruta;
            this.linea = linea;
            this.sentido = sentido;
            this.dias = dias;
        }
    }
}
