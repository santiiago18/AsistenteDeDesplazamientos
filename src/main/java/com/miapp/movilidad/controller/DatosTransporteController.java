package com.miapp.movilidad.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.miapp.movilidad.repository.gtfs.RedGtfs;
import com.miapp.movilidad.service.OperacionTrayectoException;
import com.miapp.movilidad.service.impl.DatosTransporteService;

@Controller
public class DatosTransporteController {
    private final DatosTransporteService transporte;

    public DatosTransporteController(DatosTransporteService transporte) {
        this.transporte = transporte;
    }

    @GetMapping("/transporte")
    public String consultar(Model modelo) {
        modelo.addAttribute("redes", RedGtfs.values());
        return "transporte";
    }

    @PostMapping("/transporte/actualizar")
    public String actualizar(@RequestParam RedGtfs red, RedirectAttributes redireccion) {
        try {
            transporte.actualizar(red);
            redireccion.addFlashAttribute("mensaje", "Horarios actualizados · " + red.getEtiqueta());
        } catch (OperacionTrayectoException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:/transporte";
    }
}
