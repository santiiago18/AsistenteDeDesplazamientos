package com.miapp.movilidad.controller;

import com.miapp.movilidad.dto.TramoFormulario;
import com.miapp.movilidad.dto.TrayectoFormulario;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.LineaTransporteService;
import com.miapp.movilidad.service.TrayectoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/trayectos")
public class TrayectoController {
    private final com.miapp.movilidad.security.UsuarioActual actual;
    private final TrayectoService trayectos;
    private final LineaTransporteService lineas;

    public TrayectoController(TrayectoService trayectos, LineaTransporteService lineas, com.miapp.movilidad.security.UsuarioActual actual) {
        this.actual = actual;
        this.trayectos = trayectos;
        this.lineas = lineas;
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) Long alternativaDe, Model modelo) {
        TrayectoFormulario formulario;
        Trayecto principal;

        formulario = new TrayectoFormulario();
        formulario.setUsuarioId(actual.id());
        if (alternativaDe != null) {
            principal = trayectos.obtener(alternativaDe);
            formulario = crearFormulario(principal);
            formulario.setId(null);
            formulario.setNombre("");
        }
        modelo.addAttribute("formulario", formulario);
        return prepararVista(modelo, null);
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model modelo) {
        Trayecto trayecto;

        trayecto = trayectos.obtener(id);
        modelo.addAttribute("formulario", crearFormulario(trayecto));
        return prepararVista(modelo, trayecto);
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("formulario") TrayectoFormulario formulario, BindingResult errores,
                          Model modelo, RedirectAttributes redireccion) {
        Long id;
        Trayecto trayecto;
        String vista;

        formulario.setUsuarioId(actual.id());
        id = formulario.getId();
        boolean nuevo = id == null;
        if (!errores.hasErrors()) {
            try {
                id = trayectos.guardar(formulario);
            } catch (DatoIncorrectoException excepcion) {
                errores.rejectValue(excepcion.getCampo(), "dato.incorrecto", excepcion.getMessage());
            }
        }
        if (errores.hasErrors()) {
            trayecto = null;
            if (id != null) {
                trayecto = trayectos.obtener(id);
            }
            vista = prepararVista(modelo, trayecto);
        } else {
            redireccion.addFlashAttribute("mensaje", "Trayecto guardado.");
            vista = nuevo ? "redirect:/hoy" : "redirect:/trayectos/editar/" + id;
        }
        return vista;
    }

    @PostMapping("/{id}/tramos")
    public String agregarTramo(@PathVariable Long id, @ModelAttribute TramoFormulario formulario,
                                BindingResult errores, RedirectAttributes redireccion) {
        return guardarTramo(id, null, formulario, errores, redireccion);
    }

    @PostMapping("/{id}/tramos/{tramoId}")
    public String editarTramo(@PathVariable Long id, @PathVariable Long tramoId,
                               @ModelAttribute TramoFormulario formulario, BindingResult errores,
                               RedirectAttributes redireccion) {
        return guardarTramo(id, tramoId, formulario, errores, redireccion);
    }

    @PostMapping("/{id}/tramos/{tramoId}/eliminar")
    public String eliminarTramo(@PathVariable Long id, @PathVariable Long tramoId,
                                 RedirectAttributes redireccion) {
        trayectos.eliminarTramo(id, tramoId);
        redireccion.addFlashAttribute("mensaje", "Tramo eliminado.");
        return "redirect:/trayectos/editar/" + id + "#tramos";
    }

    @GetMapping("/eliminar/{id}")
    public String confirmarEliminacion(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("trayecto", trayectos.obtener(id));
        return "trayecto-eliminar";
    }

    @PostMapping("/{id}/favorito")
    public String alternarFavorito(@PathVariable Long id, RedirectAttributes redireccion) {
        boolean favorito;

        favorito = trayectos.alternarFavorito(id);
        redireccion.addFlashAttribute("mensaje",
                favorito ? "Trayecto añadido a accesos rápidos." : "Trayecto quitado de accesos rápidos.");
        return "redirect:/trayectos";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, RedirectAttributes redireccion) {
        trayectos.eliminar(id);
        redireccion.addFlashAttribute("mensaje", "Trayecto eliminado.");
        return "redirect:/trayectos";
    }

    private String guardarTramo(Long id, Long tramoId, TramoFormulario formulario,
                                BindingResult errores, RedirectAttributes redireccion) {
        if (errores.hasErrors()) {
            redireccion.addFlashAttribute("error", "Comprueba los valores de la línea, los tiempos y la parada.");
        } else {
            try {
                trayectos.guardarTramo(id, tramoId, formulario);
                redireccion.addFlashAttribute("mensaje", "Tramo guardado.");
            } catch (DatoIncorrectoException excepcion) {
                redireccion.addFlashAttribute("error", excepcion.getMessage());
            }
        }
        return "redirect:/trayectos/editar/" + id + "#tramos";
    }

    private String prepararVista(Model modelo, Trayecto trayecto) {
        modelo.addAttribute("usuarios", java.util.List.of(actual.obtener()));
        modelo.addAttribute("trayecto", trayecto);
        if (trayecto != null) {
            modelo.addAttribute("lineas", lineas.listar());
        }
        return "trayecto-form";
    }

    private TrayectoFormulario crearFormulario(Trayecto trayecto) {
        TrayectoFormulario formulario;

        formulario = new TrayectoFormulario();
        formulario.setUsuarioId(actual.id());
        formulario.setId(trayecto.getId());
        formulario.setNombre(trayecto.getNombre());
        formulario.setOrigenNombre(trayecto.getOrigenNombre());
        formulario.setOrigenLat(trayecto.getOrigenLat());
        formulario.setOrigenLon(trayecto.getOrigenLon());
        formulario.setDestinoNombre(trayecto.getDestinoNombre());
        formulario.setDestinoLat(trayecto.getDestinoLat());
        formulario.setDestinoLon(trayecto.getDestinoLon());
        formulario.setHoraObjetivo(trayecto.getHoraObjetivo());
        formulario.setMinutosBase(trayecto.getMinutosBase() > 0 ? trayecto.getMinutosBase() : null);
        formulario.setUsuarioId(trayecto.getUsuario().getId());
        return formulario;
    }
}
