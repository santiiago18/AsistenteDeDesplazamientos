package com.miapp.movilidad.controller;

import java.time.Clock;
import java.time.LocalDateTime;
import com.miapp.movilidad.model.TramoTrayecto;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.service.AvisoTrayectoService;
import com.miapp.movilidad.service.GoogleCalendarException;
import com.miapp.movilidad.service.MonitoreoService;
import com.miapp.movilidad.service.TrayectoService;
import com.miapp.movilidad.service.impl.AgendaGoogleService;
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
    private final AgendaGoogleService agendaGoogle;
    private final Clock reloj;

    public MonitoreoController(MonitoreoService monitoreo, TrayectoService trayectos, AvisoTrayectoService avisos,
                               com.miapp.movilidad.security.UsuarioActual actual, AgendaGoogleService agendaGoogle,
                               Clock reloj) {
        this.actual = actual;
        this.monitoreo = monitoreo;
        this.trayectos = trayectos;
        this.avisos = avisos;
        this.agendaGoogle = agendaGoogle;
        this.reloj = reloj;
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/hoy";
    }

    @GetMapping("/trayectos")
    public String listar(Model modelo) {
        AgendaGoogleService.Vista google;
        java.util.List<com.miapp.movilidad.dto.EstadoTrayecto> estados;
        java.util.List<Trayecto> favoritos;
        int indice;
        Trayecto item;

        google = agendaGoogle.consultar();
        estados = monitoreo.listarEstados(actual.id());
        favoritos = new java.util.ArrayList<>();
        for (indice = 0; indice < estados.size(); indice++) {
            item = estados.get(indice).getTrayecto();
            if (item.isFavorito()) {
                favoritos.add(item);
            }
        }
        modelo.addAttribute("estados", estados);
        modelo.addAttribute("favoritos", favoritos);
        modelo.addAttribute("avisosPendientes", avisos.pendientes(actual.id()));
        modelo.addAttribute("googleConectado", google.conectado() && !google.reautorizar());
        return "trayectos";
    }

    @PostMapping("/trayectos/{id}/analizar")
    public String analizar(@PathVariable Long id, RedirectAttributes redireccion) {
        monitoreo.analizar(id);
        redireccion.addFlashAttribute("mensaje", "Análisis guardado en el historial.");
        return "redirect:/trayectos";
    }

    @PostMapping("/trayectos/{id}/calendar")
    public String agregarACalendar(@PathVariable Long id, RedirectAttributes redireccion) {
        Trayecto trayecto;
        LocalDateTime ahora;
        LocalDateTime llegada;
        LocalDateTime inicio;
        int minutos;
        int indice;

        trayecto = trayectos.obtener(id);
        ahora = LocalDateTime.now(reloj);
        llegada = ahora.toLocalDate().atTime(trayecto.getHoraObjetivo());
        if (!llegada.isAfter(ahora)) {
            llegada = llegada.plusDays(1);
        }
        if (trayecto.getMinutosBase() <= 0) {
            redireccion.addFlashAttribute("error", "Añade la duración o busca una ruta antes de crear el recordatorio de salida.");
            return "redirect:/trayectos";
        }
        minutos = trayecto.getMinutosBase();
        for (indice = 0; indice < trayecto.getTramos().size(); indice++) {
            minutos += ((TramoTrayecto) trayecto.getTramos().get(indice)).getMinutosTransbordo();
        }
        inicio = llegada.minusMinutes(minutos);
        try {
            agendaGoogle.crearRecordatorio(trayecto.getOrigenNombre(), trayecto.getDestinoNombre(),
                    inicio, llegada, trayecto.getTramos().size());
            redireccion.addFlashAttribute("mensaje",
                    "Recordatorio añadido a Google Calendar: aviso emergente 10 minutos antes.");
        } catch (GoogleCalendarException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:/trayectos";
    }

    @GetMapping("/trayectos/{id}/historial")
    public String historial(@PathVariable Long id, Model modelo) {
        modelo.addAttribute("trayecto", trayectos.obtener(id));
        modelo.addAttribute("historial", monitoreo.consultarHistorial(id));
        return "historial";
    }
}
