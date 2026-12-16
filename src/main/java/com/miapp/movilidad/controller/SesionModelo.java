package com.miapp.movilidad.controller;

import com.miapp.movilidad.security.UsuarioActual;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class SesionModelo {
    private final UsuarioActual actual;
    public SesionModelo(UsuarioActual actual) { this.actual = actual; }

    @ModelAttribute("esAdministrador")
    public boolean administrador() { return actual.administrador(); }
}
