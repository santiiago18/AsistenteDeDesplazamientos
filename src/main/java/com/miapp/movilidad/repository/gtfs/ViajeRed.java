package com.miapp.movilidad.repository.gtfs;

import java.time.LocalDate;
import java.util.List;

public record ViajeRed(RedGtfs red, String id, LocalDate fecha, int ajuste, int esperaOrientativa,
                       String linea, String sentido, String ruta, List<PasoGtfs> pasos) {
    public boolean orientativo() {
        return esperaOrientativa > 0;
    }

    public String clave() {
        return red.name() + "/" + fecha + "/" + id + "/" + ajuste;
    }

    public int llegada(PasoGtfs paso) {
        return paso.getLlegada() + ajuste;
    }

    public int salida(PasoGtfs paso) {
        return paso.getSalida() + ajuste;
    }
}
