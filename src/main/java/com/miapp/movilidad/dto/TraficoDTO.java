package com.miapp.movilidad.dto;

import java.util.List;

public class TraficoDTO {
    private List<Ruta> routes;

    public TraficoDTO() {
    }

    public TraficoDTO(List<Ruta> routes) {
        this.routes = routes;
    }

    public List<Ruta> getRoutes() {
        return routes;
    }

    public void setRoutes(List<Ruta> routes) {
        this.routes = routes;
    }

    public static class Ruta {
        private Resumen summary;

        public Ruta() {
        }

        public Ruta(Resumen summary) {
            this.summary = summary;
        }

        public Resumen getSummary() {
            return summary;
        }

        public void setSummary(Resumen summary) {
            this.summary = summary;
        }
    }

    public static class Resumen {
        private Integer travelTimeInSeconds;
        private Integer trafficDelayInSeconds;

        public Resumen() {
        }

        public Resumen(Integer travelTimeInSeconds, Integer trafficDelayInSeconds) {
            this.travelTimeInSeconds = travelTimeInSeconds;
            this.trafficDelayInSeconds = trafficDelayInSeconds;
        }

        public Integer getTravelTimeInSeconds() {
            return travelTimeInSeconds;
        }

        public void setTravelTimeInSeconds(Integer travelTimeInSeconds) {
            this.travelTimeInSeconds = travelTimeInSeconds;
        }

        public Integer getTrafficDelayInSeconds() {
            return trafficDelayInSeconds;
        }

        public void setTrafficDelayInSeconds(Integer trafficDelayInSeconds) {
            this.trafficDelayInSeconds = trafficDelayInSeconds;
        }
    }
}
