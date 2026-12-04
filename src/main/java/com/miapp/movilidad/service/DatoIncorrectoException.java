package com.miapp.movilidad.service;

public class DatoIncorrectoException extends RuntimeException {
    private final String campo;

    public DatoIncorrectoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
