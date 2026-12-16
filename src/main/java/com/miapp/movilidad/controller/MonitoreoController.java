package com.miapp.movilidad.controller;

import com.miapp.movilidad.service.MonitoreoService;
import com.miapp.movilidad.service.AvisoTrayectoService;
import com.miapp.movilidad.service.TrayectoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class MonitoreoController {
    private final com.miapp.movilidad.security.UsuarioActual actual;
    private final MonitoreoService monitoreo;
    private final TrayectoService trayectos;
    private final AvisoTrayectoService avisos;

    public MonitoreoController(MonitoreoService monitoreo, TrayectoService trayectos, AvisoTrayectoService avisos, com.miapp.movilidad.security.UsuarioActual actual) {
        this.actual = actual;
        this.monitoreo = monitoreo;
        this.trayectos = trayectos;
        this.avisos = avisos;
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/rutas";
    }

    @GetMapping("/trayectos")
    public String listar(Model modelo) {
        modelo.addAttribute("estados", monitoreo.listarEstados(actual.id()));
        modelo.addAttribute("avisosPendientes", avisos.pendientes(actual.id()));
        return "trayectos";
    }

    @PostMapping("/trayectos/{id}/analizar")
    public String analizar(@PathVariable Long id, RedirectAttributes redireccion) {
        monitoreo.analizar(id);
        redireccion.addFlashAttribute("mensaje", "Análisis guardado en el historial.");
        return "redirect:/trayectos";
    }

    @GetMapping("/trayectos/{id}/historial")
    public String historial(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("trayecto", trayectos.obtener(id));
        modelo.addAttribute("historial", monitoreo.consultarHistorial(id));
        return "historial";
    }
}
