package com.miapp.movilidad.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.miapp.movilidad.repository.gtfs.ParadaGtfs;

final class ParadasCercanas {
    static final int RADIO_ACCESO = 850;
    static final int RADIO_TRANSBORDO = 425;
    static final int MARGEN_TRANSBORDO = 180;
    private static final double CELDA = 0.008;
    private final Map<Celda, List<ParadaRuta>> cuadrantes = new HashMap<>();
    private final Map<ParadaRuta, List<Cercana>> transbordos = new HashMap<>();

    ParadasCercanas(Iterable<ParadaRuta> paradas) {
        ParadaGtfs coordenadas;
        Celda celda;

        for (ParadaRuta parada : paradas) {
            coordenadas = parada.datos();
            celda = celda(coordenadas.getLatitud(), coordenadas.getLongitud());
            cuadrantes.computeIfAbsent(celda, clave -> new ArrayList<>()).add(parada);
        }
    }

    List<Cercana> transbordos(ParadaRuta parada) {
        return transbordos.computeIfAbsent(parada, clave -> buscar(
                clave.datos().getLatitud(), clave.datos().getLongitud(), RADIO_TRANSBORDO));
    }

    List<Cercana> buscar(double latitud, double longitud, int radio) {
        List<Cercana> cercanas;
        Celda origen;
        int fila;
        int columna;

        cercanas = new ArrayList<>();
        origen = celda(latitud, longitud);
        for (fila = origen.fila - 2; fila <= origen.fila + 2; fila++) {
            for (columna = origen.columna - 2; columna <= origen.columna + 2; columna++) {
                agregar(cercanas, cuadrantes.get(new Celda(fila, columna)), latitud, longitud, radio);
            }
        }
        return cercanas;
    }

    private void agregar(List<Cercana> cercanas, List<ParadaRuta> paradas, double latitud, double longitud, int radio) {
        ParadaGtfs parada;
        double metros;

        if (paradas != null) {
            for (ParadaRuta candidata : paradas) {
                parada = candidata.datos();
                metros = distancia(latitud, longitud, parada.getLatitud(), parada.getLongitud());
                if (metros <= radio) {
                    cercanas.add(new Cercana(candidata, segundosAPie(metros)));
                }
            }
        }
    }

    static int segundosAPie(double metros) {
        return (int) Math.ceil(metros * 1.2 / 1.25);
    }

    static double distancia(double latitud, double longitud, double otraLatitud, double otraLongitud) {
        double norte;
        double este;

        norte = (otraLatitud - latitud) * 111_195;
        este = (otraLongitud - longitud) * 111_195 * Math.cos(Math.toRadians(latitud));
        return Math.hypot(norte, este);
    }

    private Celda celda(double latitud, double longitud) {
        return new Celda((int) Math.floor(latitud / CELDA), (int) Math.floor(longitud / CELDA));
    }

    record Cercana(ParadaRuta parada, int segundos) {
    }

    private record Celda(int fila, int columna) {
    }
}
