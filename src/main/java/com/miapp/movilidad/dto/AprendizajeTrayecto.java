package com.miapp.movilidad.dto;

public class AprendizajeTrayecto {
    private final int muestras;
    private final Integer mediana;
    private final Integer percentil80;

    public AprendizajeTrayecto(int muestras, Integer mediana, Integer percentil80) {
        this.muestras = muestras;
        this.mediana = mediana;
        this.percentil80 = percentil80;
    }

    public int getMuestras() {
        return muestras;
    }

    public Integer getMediana() {
        return mediana;
    }

    public Integer getPercentil80() {
        return percentil80;
    }
}
