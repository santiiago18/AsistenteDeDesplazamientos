package com.miapp.movilidad.repository.gtfs;

public class PasoGtfs {
    private final String paradaId;
    private final int llegada;
    private final int salida;
    private final int orden;
    private final boolean permiteSubir;
    private final boolean permiteBajar;

    public PasoGtfs(String paradaId, int llegada, int salida, int orden, boolean permiteSubir, boolean permiteBajar) {
        this.paradaId = paradaId;
        this.llegada = llegada;
        this.salida = salida;
        this.orden = orden;
        this.permiteSubir = permiteSubir;
        this.permiteBajar = permiteBajar;
    }

    public String getParadaId() {
        return paradaId;
    }

    public int getLlegada() {
        return llegada;
    }

    public int getSalida() {
        return salida;
    }

    public int getOrden() {
        return orden;
    }

    public boolean isPermiteSubir() {
        return permiteSubir;
    }

    public boolean isPermiteBajar() {
        return permiteBajar;
    }
}
