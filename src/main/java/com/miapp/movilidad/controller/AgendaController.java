package com.miapp.movilidad.controller;

import java.time.Clock;
import java.time.LocalDate;
import com.miapp.movilidad.dto.CitaFormulario;
import com.miapp.movilidad.model.CitaMovilidad;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.TrayectoService;
import com.miapp.movilidad.service.impl.AgendaMovilidadService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AgendaController {
    private final com.miapp.movilidad.security.UsuarioActual actual;
    private final AgendaMovilidadService agenda;
    private final TrayectoService trayectos;
    private final Clock reloj;

    public AgendaController(AgendaMovilidadService agenda, TrayectoService trayectos, Clock reloj, com.miapp.movilidad.security.UsuarioActual actual) {
        this.actual = actual;
        this.agenda = agenda;
        this.trayectos = trayectos;
        this.reloj = reloj;
    }

    @GetMapping("/agenda")
    public String listar(@RequestParam(required = false) Long trayecto, Model modelo) {
        CitaFormulario formulario;

        formulario = new CitaFormulario();
        formulario.setTrayectoId(trayecto);
        modelo.addAttribute("citaFormulario", formulario);
        cargarAgenda(modelo);
        return "agenda";
    }

    @PostMapping("/agenda")
    public String guardar(@ModelAttribute("citaFormulario") CitaFormulario formulario,
                          BindingResult errores, Model modelo) {
        Long id;
        String vista;

        id = null;
        if (!errores.hasErrors()) {
            try {
                id = agenda.guardar(formulario);
            } catch (DatoIncorrectoException excepcion) {
                errores.rejectValue(excepcion.getCampo(), "cita.incorrecta", excepcion.getMessage());
            }
        }
        if (errores.hasErrors()) {
            cargarAgenda(modelo);
            vista = "agenda";
        } else {
            vista = "redirect:/agenda/" + id;
        }
        return vista;
    }

    @GetMapping("/agenda/{id}")
    public String consultar(@PathVariable Long id, Model modelo) {
        CitaMovilidad cita;

        cita = agenda.obtener(id);
        modelo.addAttribute("cita", cita);
        modelo.addAttribute("plan", agenda.consultarPlan(cita));
        return "agenda-plan";
    }

    @PostMapping("/agenda/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes redireccion) {
        agenda.eliminar(id);
        redireccion.addFlashAttribute("mensaje", "Cita eliminada.");
        return "redirect:/agenda";
    }

    private void cargarAgenda(Model modelo) {
        LocalDate hoy;

        hoy = LocalDate.now(reloj);
        modelo.addAttribute("citas", agenda.listarDelUsuario(actual.id(), hoy, hoy.plusDays(32)));
        modelo.addAttribute("trayectos", trayectos.listar(actual.id()));
    }
}
