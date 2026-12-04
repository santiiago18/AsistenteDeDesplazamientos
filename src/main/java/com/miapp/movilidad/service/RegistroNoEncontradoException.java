package com.miapp.movilidad.service;

public class RegistroNoEncontradoException extends RuntimeException {
    public RegistroNoEncontradoException(String registro) {
        super(registro + " no existe o se ha eliminado.");
    }
}
