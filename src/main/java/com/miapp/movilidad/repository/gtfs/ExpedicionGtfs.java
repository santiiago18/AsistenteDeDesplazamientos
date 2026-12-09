package com.miapp.movilidad.repository.gtfs;

import java.util.List;

public class ExpedicionGtfs {
    private final String id;
    private final String ruta;
    private final String destino;
    private final ServicioGtfs servicio;
    private final List<PasoGtfs> pasos;
    private final List<FrecuenciaGtfs> frecuencias;

    public ExpedicionGtfs(String id, String ruta, String destino, ServicioGtfs servicio,
                         List<PasoGtfs> pasos, List<FrecuenciaGtfs> frecuencias) {
        this.id = id;
        this.ruta = ruta;
        this.destino = destino;
        this.servicio = servicio;
        this.pasos = pasos;
        this.frecuencias = frecuencias;
    }

    public String getId() {
        return id;
    }

    public String getRuta() {
        return ruta;
    }

    public String getDestino() {
        return destino;
    }

    public ServicioGtfs getServicio() {
        return servicio;
    }

    public List<PasoGtfs> getPasos() {
        return pasos;
    }

    public List<FrecuenciaGtfs> getFrecuencias() {
        return frecuencias;
    }
}
