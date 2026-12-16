package com.miapp.movilidad.controller;

import com.miapp.movilidad.security.UsuarioActual;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccesoController {
    private final UsuarioActual actual;
    private final boolean configurado;

    public AccesoController(UsuarioActual actual, @Value("${app.google-calendar.client-id}") String id,
                            @Value("${app.google-calendar.client-secret}") String secreto) {
        this.actual = actual;
        configurado = !id.isBlank() && !secreto.isBlank();
    }

    @GetMapping("/login")
    public String login(Model modelo) {
        modelo.addAttribute("googleConfigurado", configurado);
        return "login";
    }

    @GetMapping("/perfil")
    public String perfil(Model modelo) {
        modelo.addAttribute("cuenta", actual.obtener());
        return "perfil";
    }
}
