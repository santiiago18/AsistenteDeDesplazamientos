package com.miapp.movilidad.repository.gtfs;

public class ParadaGtfs {
    private final String id;
    private final String nombre;
    private final double latitud;
    private final double longitud;

    public ParadaGtfs(String id, String nombre, double latitud, double longitud) {
        this.id = id;
        this.nombre = nombre;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public double getLatitud() {
        return latitud;
    }

    public double getLongitud() {
        return longitud;
    }
}
