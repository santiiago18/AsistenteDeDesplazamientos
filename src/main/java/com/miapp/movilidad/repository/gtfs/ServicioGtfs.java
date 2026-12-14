package com.miapp.movilidad.repository.gtfs;

import java.time.LocalDate;
import java.util.Map;

public class ServicioGtfs {
    private final LocalDate inicio;
    private final LocalDate fin;
    private final int dias;
    private final Map<LocalDate, Boolean> excepciones;

    public ServicioGtfs(LocalDate inicio, LocalDate fin, int dias, Map<LocalDate, Boolean> excepciones) {
        this.inicio = inicio;
        this.fin = fin;
        this.dias = dias;
        this.excepciones = excepciones;
    }

    public LocalDate getInicio() {
        return inicio;
    }

    public LocalDate getFin() {
        return fin;
    }

    public int getDias() {
        return dias;
    }

    public Map<LocalDate, Boolean> getExcepciones() {
        return excepciones;
    }

    public boolean circula(LocalDate fecha) {
        Boolean excepcion;
        boolean activo;

        excepcion = excepciones.get(fecha);
        activo = false;
        if (excepcion != null) {
            activo = excepcion;
        } else if (inicio != null && !fecha.isBefore(inicio) && !fecha.isAfter(fin)) {
            activo = (dias & (1 << (fecha.getDayOfWeek().getValue() - 1))) != 0;
        }
        return activo;
    }

    public boolean circulaPorPatronSemanal(LocalDate fecha) {
        Boolean excepcion;

        excepcion = excepciones.get(fecha);
        if (excepcion != null) {
            return excepcion;
        }
        return (dias & (1 << (fecha.getDayOfWeek().getValue() - 1))) != 0;
    }
}
