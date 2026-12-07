package com.miapp.movilidad.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ClimaDTO {
    private Actual current;

    public ClimaDTO() {
    }

    public ClimaDTO(Actual current) {
        this.current = current;
    }

    public Actual getCurrent() {
        return current;
    }

    public void setCurrent(Actual current) {
        this.current = current;
    }

    public static class Actual {
        @JsonProperty("temperature_2m")
        private Double temperatura;
        private Double precipitation;
        @JsonProperty("weather_code")
        private Integer codigoTiempo;

        public Actual() {
        }

        public Actual(Double temperatura, Double precipitation, Integer codigoTiempo) {
            this.temperatura = temperatura;
            this.precipitation = precipitation;
            this.codigoTiempo = codigoTiempo;
        }

        public Double getTemperatura() {
            return temperatura;
        }

        public void setTemperatura(Double temperatura) {
            this.temperatura = temperatura;
        }

        public Double getPrecipitation() {
            return precipitation;
        }

        public void setPrecipitation(Double precipitation) {
            this.precipitation = precipitation;
        }

        public Integer getCodigoTiempo() {
            return codigoTiempo;
        }

        public void setCodigoTiempo(Integer codigoTiempo) {
            this.codigoTiempo = codigoTiempo;
        }
    }
}
