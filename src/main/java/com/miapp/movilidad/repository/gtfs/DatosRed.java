package com.miapp.movilidad.repository.gtfs;

import java.util.List;
import java.util.Map;

public record DatosRed(RedGtfs red, Map<String, ParadaGtfs> paradas, List<ViajeRed> viajes,
                       boolean calendarioFrecuenciasExtrapolado) {
}
