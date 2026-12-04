package com.miapp.movilidad.controller;

import com.miapp.movilidad.dto.LineaFormulario;
import com.miapp.movilidad.model.LineaTransporte;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.LineaTransporteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/lineas")
public class LineaTransporteController {
    private final LineaTransporteService servicio;

    public LineaTransporteController(LineaTransporteService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public String listar(Model modelo) {
        modelo.addAttribute("formulario", new LineaFormulario());
        return prepararVista(modelo);
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model modelo) {
        LineaTransporte linea;
        LineaFormulario formulario;

        linea = servicio.obtener(id);
        formulario = new LineaFormulario();
        formulario.setId(linea.getId());
        formulario.setCodigo(linea.getCodigo());
        formulario.setTipo(linea.getTipo());
        formulario.setDescripcion(linea.getDescripcion());
        modelo.addAttribute("formulario", formulario);
        return prepararVista(modelo);
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("formulario") LineaFormulario formulario, BindingResult errores,
                          Model modelo, RedirectAttributes redireccion) {
        String vista;

        if (!errores.hasErrors()) {
            try {
                servicio.guardar(formulario);
            } catch (DatoIncorrectoException excepcion) {
                errores.rejectValue(excepcion.getCampo(), "dato.incorrecto", excepcion.getMessage());
            }
        }
        if (errores.hasErrors()) {
            vista = prepararVista(modelo);
        } else {
            redireccion.addFlashAttribute("mensaje", "Línea guardada.");
            vista = "redirect:/lineas";
        }
        return vista;
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, RedirectAttributes redireccion) {
        try {
            servicio.eliminar(id);
            redireccion.addFlashAttribute("mensaje", "Línea eliminada.");
        } catch (DatoIncorrectoException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:/lineas";
    }

    private String prepararVista(Model modelo) {
        modelo.addAttribute("lineas", servicio.listar());
        return "lineas";
    }
}

