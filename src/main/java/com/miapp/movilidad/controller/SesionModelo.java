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

    @ModelAttribute("usuarioNombre")
    public String usuarioNombre() {
        try {
            return actual.obtener().getNombre();
        } catch (RuntimeException e) {
            return "";
        }
    }

    @ModelAttribute("usuarioInicial")
    public String usuarioInicial() {
        String nombre = usuarioNombre();
        if (nombre == null || nombre.isBlank()) {
            return "U";
        }
        return nombre.trim().substring(0, 1).toUpperCase();
    }
}
