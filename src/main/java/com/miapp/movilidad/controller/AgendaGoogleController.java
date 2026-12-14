package com.miapp.movilidad.controller;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import com.miapp.movilidad.dto.BusquedaRutaFormulario;
import com.miapp.movilidad.dto.EventoGoogle;
import com.miapp.movilidad.dto.UbicacionTransporte;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.GoogleCalendarException;
import com.miapp.movilidad.service.impl.AgendaGoogleService;
import com.miapp.movilidad.service.impl.CustodiaGoogle;
import com.miapp.movilidad.service.impl.LugaresService;
import com.miapp.movilidad.service.impl.RutasCombinadasService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

@Controller
@RequestMapping("/agenda/google")
public class AgendaGoogleController {
    private static final String COOKIE = "agenda_google";
    private static final String PETICION = "google.autorizacion";
    private static final String CSRF = "google.csrf";
    private final AgendaGoogleService agenda;
    private final CustodiaGoogle custodia;
    private final LugaresService lugares;
    private final RutasCombinadasService rutas;
    private final Clock reloj;

    public AgendaGoogleController(AgendaGoogleService agenda, CustodiaGoogle custodia, LugaresService lugares,
                                  RutasCombinadasService rutas, Clock reloj) {
        this.agenda = agenda;
        this.custodia = custodia;
        this.lugares = lugares;
        this.rutas = rutas;
        this.reloj = reloj;
    }

    @GetMapping
    public String consultar(@CookieValue(name = COOKIE, required = false) String navegador,
                            HttpSession sesion, HttpServletResponse respuesta, Model modelo) {
        AgendaGoogleService.Vista vista;

        respuesta.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        respuesta.setHeader("Referrer-Policy", "no-referrer");
        vista = agenda.consultar(navegador);
        modelo.addAttribute("configurado", agenda.configurado());
        modelo.addAttribute("google", vista);
        modelo.addAttribute("csrfGoogle", csrf(sesion));
        if (vista.origen() != null && !vista.reautorizar()) {
            vista.eventos().stream().filter(evento -> !evento.lugar().isBlank()).findFirst()
                    .ifPresent(evento -> prepararProximo(vista.origen(), evento, modelo));
        }
        return "agenda-google";
    }

    @PostMapping("/conectar")
    public RedirectView conectar(@RequestParam String csrfGoogle, HttpSession sesion) {
        Solicitud solicitud;
        RedirectView redireccion;

        validarCsrf(csrfGoogle, sesion);
        if (!agenda.configurado()) {
            return new RedirectView("/agenda/google", true);
        }
        solicitud = new Solicitud(custodia.nuevoIdentificador(), custodia.nuevoIdentificador(),
                reloj.instant().plusSeconds(600));
        sesion.setAttribute(PETICION, solicitud);
        redireccion = new RedirectView(agenda.enlaceGoogle(solicitud.estado, solicitud.verificador));
        redireccion.setExposeModelAttributes(false);
        redireccion.setPropagateQueryParams(false);
        redireccion.setStatusCode(HttpStatus.SEE_OTHER);
        return redireccion;
    }

    @GetMapping("/callback")
    public String callback(@RequestParam(required = false) String code, @RequestParam(required = false) String state,
                           @RequestParam(required = false) String error, HttpSession sesion,
                           @CookieValue(name = COOKIE, required = false) String anterior,
                           jakarta.servlet.http.HttpServletRequest peticion, HttpServletResponse respuesta,
                           RedirectAttributes redireccion) {
        Solicitud solicitud;
        String navegador;

        respuesta.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        respuesta.setHeader("Referrer-Policy", "no-referrer");
        solicitud = (Solicitud) sesion.getAttribute(PETICION);
        sesion.removeAttribute(PETICION);
        if (solicitud == null || !reloj.instant().isBefore(solicitud.vence) || !custodia.coincide(solicitud.estado, state)) {
            redireccion.addFlashAttribute("error", "La autorización ha caducado. Empieza de nuevo desde la agenda.");
        } else if (error != null || code == null || code.isBlank()) {
            redireccion.addFlashAttribute("error", "La autorización de Google Calendar se canceló.");
        } else {
            try {
                navegador = agenda.conectar(code, solicitud.verificador, anterior);
                peticion.changeSessionId();
                guardarCookie(respuesta, navegador, peticion.isSecure(), false);
                redireccion.addFlashAttribute("mensaje", "Google Calendar conectado.");
            } catch (GoogleCalendarException excepcion) {
                redireccion.addFlashAttribute("error", excepcion.getMessage());
            }
        }
        return "redirect:/agenda/google";
    }

    @PostMapping("/origen")
    public String guardarOrigen(@RequestParam String csrfGoogle, @RequestParam String origen,
                                @RequestParam double origenLat, @RequestParam double origenLon,
                                @CookieValue(name = COOKIE, required = false) String navegador,
                                HttpSession sesion, RedirectAttributes redireccion) {
        validarCsrf(csrfGoogle, sesion);
        if (origen.isBlank() || origen.length() > 180 || !Double.isFinite(origenLat) || !Double.isFinite(origenLon)
                || Math.abs(origenLat) > 85 || Math.abs(origenLon) > 180) {
            redireccion.addFlashAttribute("error", "Selecciona un punto de origen válido.");
        } else {
            try {
                agenda.definirOrigen(navegador, new UbicacionTransporte(origen.strip(), origenLat, origenLon));
                redireccion.addFlashAttribute("mensaje", "Origen habitual guardado.");
            } catch (GoogleCalendarException excepcion) {
                redireccion.addFlashAttribute("error", excepcion.getMessage());
            }
        }
        return "redirect:/agenda/google";
    }

    @PostMapping("/recordatorio")
    public String crearRecordatorio(@RequestParam String csrfGoogle,
                                    @RequestParam String origen, @RequestParam double origenLat,
                                    @RequestParam double origenLon, @RequestParam String destino,
                                    @RequestParam double destinoLat, @RequestParam double destinoLon,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime llegadaObjetivo,
                                    @RequestParam(defaultValue = "0") int transbordos,
                                    @RequestParam(defaultValue = "false") boolean salirAhora,
                                    @CookieValue(name = COOKIE, required = false) String navegador,
                                    HttpSession sesion, RedirectAttributes redireccion) {
        validarCsrf(csrfGoogle, sesion);
        redireccionarBusqueda(redireccion, origen, origenLat, origenLon, destino, destinoLat, destinoLon,
                llegadaObjetivo, salirAhora);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (origen.isBlank() || destino.isBlank() || origen.length() > 180 || destino.length() > 180
                || !puntoValido(origenLat, origenLon) || !puntoValido(destinoLat, destinoLon)
                || transbordos < 0 || transbordos > 20 || inicio.isBefore(ahora.minusMinutes(10))
                || inicio.isAfter(ahora.plusDays(14)) || !fin.isAfter(inicio)
                || Duration.between(inicio, fin).toMinutes() > 720) {
            redireccion.addFlashAttribute("error", "No se pudo guardar: revisa la hora y los puntos del viaje.");
        } else {
            try {
                agenda.crearRecordatorio(navegador, origen.strip(), destino.strip(), inicio, fin, transbordos);
                redireccion.addFlashAttribute("mensaje", "Recordatorio añadido a Google Calendar: aviso emergente 10 minutos antes.");
            } catch (GoogleCalendarException excepcion) {
                redireccion.addFlashAttribute("error", excepcion.getMessage());
            }
        }
        return "redirect:/rutas";
    }

    @PostMapping("/desconectar")
    public String desconectar(@RequestParam String csrfGoogle, HttpSession sesion,
                              @CookieValue(name = COOKIE, required = false) String navegador,
                              jakarta.servlet.http.HttpServletRequest peticion, HttpServletResponse respuesta) {
        validarCsrf(csrfGoogle, sesion);
        agenda.desconectar(navegador);
        guardarCookie(respuesta, "", peticion.isSecure(), true);
        return "redirect:/agenda/google";
    }

    @GetMapping("/evento")
    public String planificarEvento(@RequestParam String id,
            @CookieValue(name = COOKIE, required = false) String navegador,
            HttpServletResponse respuesta, RedirectAttributes redireccion) {
        AgendaGoogleService.Vista vista;
        EventoGoogle evento;
        UbicacionTransporte destino;

        respuesta.setHeader("Referrer-Policy", "no-referrer");
        respuesta.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        vista = agenda.consultar(navegador);
        evento = vista.eventos().stream().filter(elemento -> Objects.equals(elemento.id(), id)).findFirst().orElse(null);
        if (evento == null || vista.reautorizar()) {
            return "redirect:/agenda/google";
        }
        destino = lugares.resolverEvento(evento.lugar()).orElse(null);
        agregarPunto(redireccion, "origen", vista.origen());
        agregarPunto(redireccion, "destino", destino);
        redireccion.addAttribute("llegada", evento.inicio().withSecond(0).withNano(0).toString());
        if (destino == null && !evento.lugar().isBlank() && evento.lugar().length() <= 180) {
            redireccion.addAttribute("destino", evento.lugar());
        }
        if (destino != null && vista.origen() != null) {
            redireccion.addAttribute("calcular", true);
        }
        return "redirect:/rutas";
    }

    private void prepararProximo(UbicacionTransporte origen, EventoGoogle evento, Model modelo) {
        UbicacionTransporte destino;
        BusquedaRutaFormulario formulario;

        destino = lugares.resolverEvento(evento.lugar()).orElse(null);
        if (destino != null) {
            formulario = new BusquedaRutaFormulario();
            formulario.setOrigen(origen.nombre());
            formulario.setOrigenLat(origen.latitud());
            formulario.setOrigenLon(origen.longitud());
            formulario.setDestino(destino.nombre());
            formulario.setDestinoLat(destino.latitud());
            formulario.setDestinoLon(destino.longitud());
            formulario.setLlegada(evento.inicio());
            try {
                modelo.addAttribute("proximo", evento);
                modelo.addAttribute("proximaRuta", rutas.buscar(formulario));
            } catch (DatoIncorrectoException excepcion) {
                modelo.addAttribute("avisoRuta", excepcion.getMessage());
            }
        }
    }

    private void agregarPunto(RedirectAttributes redireccion, String campo, UbicacionTransporte punto) {
        if (punto != null) {
            redireccion.addAttribute(campo, punto.nombre());
            redireccion.addAttribute(campo + "Lat", punto.latitud());
            redireccion.addAttribute(campo + "Lon", punto.longitud());
        }
    }

    private boolean puntoValido(double latitud, double longitud) {
        return Double.isFinite(latitud) && Double.isFinite(longitud)
                && Math.abs(latitud) <= 85 && Math.abs(longitud) <= 180;
    }

    private void redireccionarBusqueda(RedirectAttributes redireccion, String origen, double origenLat,
                                       double origenLon, String destino, double destinoLat, double destinoLon,
                                       LocalDateTime llegada, boolean salirAhora) {
        redireccion.addAttribute("origen", origen);
        redireccion.addAttribute("origenLat", origenLat);
        redireccion.addAttribute("origenLon", origenLon);
        redireccion.addAttribute("destino", destino);
        redireccion.addAttribute("destinoLat", destinoLat);
        redireccion.addAttribute("destinoLon", destinoLon);
        redireccion.addAttribute("llegada", llegada.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        redireccion.addAttribute("salirAhora", salirAhora);
        redireccion.addAttribute("calcular", true);
    }

    private String csrf(HttpSession sesion) {
        String valor;

        valor = (String) sesion.getAttribute(CSRF);
        if (valor == null) {
            valor = custodia.nuevoIdentificador();
            sesion.setAttribute(CSRF, valor);
        }
        return valor;
    }

    private void validarCsrf(String valor, HttpSession sesion) {
        if (!custodia.coincide(csrf(sesion), valor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private void guardarCookie(HttpServletResponse respuesta, String valor, boolean seguro, boolean borrar) {
        respuesta.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(COOKIE, "")
                .httpOnly(true).secure(seguro).sameSite("Lax").path("/agenda/google")
                .maxAge(Duration.ZERO).build().toString());
        respuesta.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(COOKIE, valor)
                .httpOnly(true).secure(seguro).sameSite("Lax").path("/")
                .maxAge(borrar ? Duration.ZERO : AgendaGoogleService.DURACION_VINCULO).build().toString());
    }

    private record Solicitud(String estado, String verificador, Instant vence) {
    }
}
