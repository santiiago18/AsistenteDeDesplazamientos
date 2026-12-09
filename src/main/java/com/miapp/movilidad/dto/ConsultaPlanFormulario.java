package com.miapp.movilidad.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;

public class ConsultaPlanFormulario {
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaPrueba;

    private Integer retrasoSimulado;

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHoraPrueba() {
        return horaPrueba;
    }

    public void setHoraPrueba(LocalTime horaPrueba) {
        this.horaPrueba = horaPrueba;
    }

    public Integer getRetrasoSimulado() {
        return retrasoSimulado;
    }

    public void setRetrasoSimulado(Integer retrasoSimulado) {
        this.retrasoSimulado = retrasoSimulado;
    }
}
