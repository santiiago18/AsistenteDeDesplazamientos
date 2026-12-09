package com.miapp.movilidad.dto;

import java.time.LocalDateTime;
import java.util.List;

public class PlanTrayecto {
    private final LocalDateTime objetivo;
    private final LocalDateTime consulta;
    private final List<OpcionPlan> opciones;
    private final OpcionPlan recomendada;
    private final String motivo;

    public PlanTrayecto(LocalDateTime objetivo, LocalDateTime consulta, List<OpcionPlan> opciones,
                       OpcionPlan recomendada, String motivo) {
        this.objetivo = objetivo;
        this.consulta = consulta;
        this.opciones = opciones;
        this.recomendada = recomendada;
        this.motivo = motivo;
    }

    public LocalDateTime getObjetivo() {
        return objetivo;
    }

    public LocalDateTime getConsulta() {
        return consulta;
    }

    public List<OpcionPlan> getOpciones() {
        return opciones;
    }

    public OpcionPlan getRecomendada() {
        return recomendada;
    }

    public String getMotivo() {
        return motivo;
    }
}
