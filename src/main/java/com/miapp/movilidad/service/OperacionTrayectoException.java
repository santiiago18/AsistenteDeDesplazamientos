package com.miapp.movilidad.service;

public class OperacionTrayectoException extends RuntimeException {
    public OperacionTrayectoException(String mensaje) {
        super(mensaje);
    }

    public OperacionTrayectoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
