package com.miapp.movilidad.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ClimaDTO(Actual current) {
    public record Actual(@JsonProperty("temperature_2m") Double temperatura,
                         Double precipitation,
                         @JsonProperty("weather_code") Integer codigoTiempo) {
    }
}
