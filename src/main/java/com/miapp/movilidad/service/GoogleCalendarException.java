package com.miapp.movilidad.service;

public class GoogleCalendarException extends RuntimeException {
    private final boolean reconectar;

    public GoogleCalendarException(String mensaje, boolean reconectar) {
        super(mensaje);
        this.reconectar = reconectar;
    }

    public boolean requiereReconectar() {
        return reconectar;
    }
}
