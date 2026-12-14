package com.miapp.movilidad.dto;

import java.time.LocalDateTime;
import java.util.List;

public record RutaCombinada(LocalDateTime salida, LocalDateTime llegada, List<Etapa> etapas, String aviso,
                            boolean seguimiento, boolean consultarEnDirecto, boolean aTiempo,
                            List<String> redesSinHorarios, List<Opcion> opciones) {
    public record Opcion(LocalDateTime salida, LocalDateTime llegada, List<Etapa> etapas, int duracionMinutos,
                         int transbordos, int caminataMetros, boolean aTiempo) {
    }

    public record Coordenada(String nombre, double latitud, double longitud) {
    }

    public record Etapa(String accion, String detalle, LocalDateTime desde, LocalDateTime hasta, String fuente,
                        String enlace, String viaje, Integer bajar, boolean actualizado,
                        List<Coordenada> coordenadas) {
    }
}
