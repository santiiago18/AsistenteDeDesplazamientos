package com.miapp.movilidad.repository.gtfs;

public class FrecuenciaGtfs {
    private final int inicio;
    private final int fin;
    private final int intervalo;
    private final boolean exacta;

    public FrecuenciaGtfs(int inicio, int fin, int intervalo, boolean exacta) {
        this.inicio = inicio;
        this.fin = fin;
        this.intervalo = intervalo;
        this.exacta = exacta;
    }

    public int getInicio() {
        return inicio;
    }

    public int getFin() {
        return fin;
    }

    public int getIntervalo() {
        return intervalo;
    }

    public boolean isExacta() {
        return exacta;
    }
}
