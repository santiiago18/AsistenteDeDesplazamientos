package com.miapp.movilidad.service.impl;

import java.util.Map;
import com.miapp.movilidad.repository.gtfs.PasoGtfs;
import com.miapp.movilidad.repository.gtfs.ViajeRed;

record ViajeRuta(ViajeRed horario, Map<String, ParadaRuta> paradas, Map<Integer, Cambio> cambios,
                 boolean cancelado, boolean actualizado) {
    static ViajeRuta publicado(ViajeRed viaje, Map<String, ParadaRuta> paradas) {
        return new ViajeRuta(viaje, paradas, Map.of(), false, false);
    }

    int llegada(PasoGtfs paso) {
        Cambio cambio = cambios.get(paso.getOrden());
        return cambio == null ? horario.llegada(paso) : cambio.llegada();
    }

    int salida(PasoGtfs paso) {
        Cambio cambio = cambios.get(paso.getOrden());
        return cambio == null ? horario.salida(paso) : cambio.salida();
    }

    int limiteEmbarque(PasoGtfs paso) {
        return salida(paso) - horario.esperaOrientativa();
    }

    boolean permiteSubir(PasoGtfs paso) {
        return paso.isPermiteSubir() && atiende(paso);
    }

    boolean permiteBajar(PasoGtfs paso) {
        return paso.isPermiteBajar() && atiende(paso);
    }

    private boolean atiende(PasoGtfs paso) {
        Cambio cambio = cambios.get(paso.getOrden());
        return cambio == null || !cambio.omitida();
    }

    record Cambio(int llegada, int salida, boolean omitida) {
    }
}
