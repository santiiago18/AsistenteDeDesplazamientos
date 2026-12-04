package com.miapp.movilidad.controller;

import com.miapp.movilidad.dto.UsuarioFormulario;
import com.miapp.movilidad.model.Usuario;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.UsuarioService;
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
@RequestMapping("/usuarios")
public class UsuarioController {
    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public String listar(Model modelo) {
        modelo.addAttribute("formulario", new UsuarioFormulario());
        return prepararVista(modelo);
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model modelo) {
        Usuario usuario;
        UsuarioFormulario formulario;

        usuario = servicio.obtener(id);
        formulario = new UsuarioFormulario();
        formulario.setId(usuario.getId());
        formulario.setNombre(usuario.getNombre());
        formulario.setEmail(usuario.getEmail());
        formulario.setUrlCalendarioIcs(usuario.getUrlCalendarioIcs());
        modelo.addAttribute("formulario", formulario);
        return prepararVista(modelo);
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("formulario") UsuarioFormulario formulario, BindingResult errores,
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
            formulario.setContrasena(null);
            vista = prepararVista(modelo);
        } else {
            redireccion.addFlashAttribute("mensaje", "Usuario guardado.");
            vista = "redirect:/usuarios";
        }
        return vista;
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, RedirectAttributes redireccion) {
        try {
            servicio.eliminar(id);
            redireccion.addFlashAttribute("mensaje", "Usuario eliminado.");
        } catch (DatoIncorrectoException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:/usuarios";
    }

    private String prepararVista(Model modelo) {
        modelo.addAttribute("usuarios", servicio.listar());
        return "usuarios";
    }
}
