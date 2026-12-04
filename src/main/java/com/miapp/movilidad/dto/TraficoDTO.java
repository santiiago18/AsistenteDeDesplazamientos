package com.miapp.movilidad.dto;

import java.util.List;

public record TraficoDTO(List<Ruta> routes) {
    public record Ruta(Resumen summary) {
    }

    public record Resumen(Integer travelTimeInSeconds, Integer trafficDelayInSeconds) {
    }
}
