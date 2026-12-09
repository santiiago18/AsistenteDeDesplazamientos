package com.miapp.movilidad.repository.gtfs;

import java.util.List;
import java.util.Map;

public class LineaGtfs {
    private final RedGtfs red;
    private final Map<String, ParadaGtfs> paradas;
    private final List<ExpedicionGtfs> expediciones;

    public LineaGtfs(RedGtfs red, Map<String, ParadaGtfs> paradas, List<ExpedicionGtfs> expediciones) {
        this.red = red;
        this.paradas = paradas;
        this.expediciones = expediciones;
    }

    public RedGtfs getRed() {
        return red;
    }

    public Map<String, ParadaGtfs> getParadas() {
        return paradas;
    }

    public List<ExpedicionGtfs> getExpediciones() {
        return expediciones;
    }
}
