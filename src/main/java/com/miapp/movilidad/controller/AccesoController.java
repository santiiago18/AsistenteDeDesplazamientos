package com.miapp.movilidad.controller;

import com.miapp.movilidad.repository.CitaMovilidadRepository;
import com.miapp.movilidad.repository.EspacioPersonalRepository;
import com.miapp.movilidad.repository.VinculoGoogleRepository;
import com.miapp.movilidad.security.UsuarioActual;
import com.miapp.movilidad.service.UsuarioService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccesoController {
    private final UsuarioActual actual;
    private final UsuarioService usuarios;
    private final VinculoGoogleRepository vinculos;
    private final CitaMovilidadRepository citas;
    private final EspacioPersonalRepository espacios;
    private final boolean configurado;
    private final com.miapp.movilidad.service.impl.TelegramBotService telegram;
    private final com.miapp.movilidad.repository.AvisoTelegramRepository avisosTelegram;

    public AccesoController(UsuarioActual actual, UsuarioService usuarios, VinculoGoogleRepository vinculos,
                            CitaMovilidadRepository citas, EspacioPersonalRepository espacios,
                            @Value("${app.google-calendar.client-id}") String id,
                            @Value("${app.google-calendar.client-secret}") String secreto,
                            com.miapp.movilidad.service.impl.TelegramBotService telegram,
                            com.miapp.movilidad.repository.AvisoTelegramRepository avisosTelegram) {
        this.actual = actual;
        this.usuarios = usuarios;
        this.vinculos = vinculos;
        this.citas = citas;
        this.espacios = espacios;
        this.telegram = telegram;
        this.avisosTelegram = avisosTelegram;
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
        modelo.addAttribute("telegramConfigurado", telegram.configurado());
        return "perfil";
    }

    @PostMapping("/perfil/telegram/vincular")
    public String vincularTelegram(RedirectAttributes redireccion) {
        if (!telegram.configurado()) { redireccion.addFlashAttribute("error", "Configura TELEGRAM_BOT_TOKEN y reinicia la aplicación."); return "redirect:/perfil"; }
        redireccion.addFlashAttribute("codigoTelegram", telegram.crearCodigo(actual.obtener()));
        return "redirect:/perfil";
    }

    @PostMapping("/perfil/eliminar-datos")
    @Transactional
    public String eliminarTodosMisDatos(@RequestParam(defaultValue = "") String confirmacion,
                                        HttpServletRequest peticion,
                                        RedirectAttributes redireccion) throws ServletException {
        Long id;
        HttpSession sesion;

        if (!"ELIMINAR".equals(confirmacion.strip())) {
            redireccion.addFlashAttribute("error", "Escribe ELIMINAR para confirmar el borrado completo de tus datos.");
            return "redirect:/perfil";
        }
        id = actual.id();
        citas.deleteByTrayectoUsuarioId(id);
        avisosTelegram.borrarDelUsuario(id);
        vinculos.deleteByUsuarioId(id);
        espacios.deleteById(id);
        usuarios.eliminar(id);
        peticion.logout();
        sesion = peticion.getSession(false);
        if (sesion != null) {
            sesion.invalidate();
        }
        return "redirect:/login?salida";
    }
}
