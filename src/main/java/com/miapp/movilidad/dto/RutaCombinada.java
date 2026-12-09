package com.miapp.movilidad.dto;

import java.time.LocalDateTime;
import java.util.List;

public record RutaCombinada(LocalDateTime salida, LocalDateTime llegada, List<Etapa> etapas, String aviso,
                            boolean seguimiento, boolean consultarEnDirecto, boolean aTiempo,
                            List<String> redesSinHorarios) {
    public record Etapa(String accion, String detalle, LocalDateTime desde, LocalDateTime hasta, String fuente,
                        String enlace, String viaje, Integer bajar, boolean actualizado) {
    }
}
