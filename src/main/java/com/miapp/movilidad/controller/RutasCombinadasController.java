package com.miapp.movilidad.controller;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import com.miapp.movilidad.dto.BusquedaRutaFormulario;
import com.miapp.movilidad.dto.UbicacionTransporte;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.TrayectoService;
import com.miapp.movilidad.service.impl.RutasCombinadasService;
import com.miapp.movilidad.service.impl.LugaresService;
import com.miapp.movilidad.service.impl.AgendaGoogleService;
import com.miapp.movilidad.service.impl.CustodiaGoogle;
import com.miapp.movilidad.service.impl.UbicacionesTransporteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.CookieValue;
import jakarta.servlet.http.HttpSession;

@Controller
public class RutasCombinadasController {
    private static final String GOOGLE_CSRF = "google.csrf";
    private final RutasCombinadasService rutas;
    private final UbicacionesTransporteService ubicaciones;
    private final LugaresService lugares;
    private final TrayectoService trayectos;
    private final Clock reloj;
    private final AgendaGoogleService agendaGoogle;
    private final CustodiaGoogle custodiaGoogle;

    public RutasCombinadasController(RutasCombinadasService rutas, UbicacionesTransporteService ubicaciones,
                                     TrayectoService trayectos, Clock reloj, LugaresService lugares,
                                     AgendaGoogleService agendaGoogle, CustodiaGoogle custodiaGoogle) {
        this.rutas = rutas;
        this.ubicaciones = ubicaciones;
        this.trayectos = trayectos;
        this.reloj = reloj;
        this.lugares = lugares;
        this.agendaGoogle = agendaGoogle;
        this.custodiaGoogle = custodiaGoogle;
    }

    @GetMapping("/rutas")
    public String buscar(@ModelAttribute("busqueda") BusquedaRutaFormulario formulario, BindingResult errores,
                          @RequestParam(required = false) Long trayecto,
                          @RequestParam(defaultValue = "false") boolean calcular, Model modelo,
                          @CookieValue(name = "agenda_google", required = false) String navegador,
                          HttpSession sesion) {
        if (trayecto != null && !errores.hasErrors()) {
            cargarTrayecto(formulario, trayectos.obtener(trayecto));
            calcular = true;
        }
        // "Salir ahora" is submitted as a field on the form, while the other
        // submit button requests calcular=true. Treat both as route searches.
        calcular = calcular || formulario.isSalirAhora();
        if (calcular && !errores.hasErrors()) {
            try {
                modelo.addAttribute("ruta", rutas.buscar(formulario));
            } catch (DatoIncorrectoException excepcion) {
                errores.rejectValue(excepcion.getCampo(), "ruta.dato", excepcion.getMessage());
            }
        }
        if (!calcular && formulario.getLlegada() == null) {
            formulario.setLlegada(LocalDateTime.now(reloj).plusHours(1).withSecond(0).withNano(0));
        }
        AgendaGoogleService.Vista google = agendaGoogle.consultar(navegador);
        modelo.addAttribute("googleConectado", google.conectado() && !google.reautorizar());
        modelo.addAttribute("googleNecesitaReautorizar", google.conectado() && google.reautorizar());
        modelo.addAttribute("csrfGoogle", csrfGoogle(sesion));
        return "rutas-combinadas";
    }

    @GetMapping("/rutas/paradas")
    @ResponseBody
    public List<UbicacionTransporte> sugerir(@RequestParam(defaultValue = "") String q) {
        return ubicaciones.sugerir(q);
    }

    @GetMapping("/rutas/lugares")
    @ResponseBody
    public List<UbicacionTransporte> lugares(@RequestParam(defaultValue = "") String q) {
        return lugares.buscar(q);
    }

    private void cargarTrayecto(BusquedaRutaFormulario formulario, Trayecto trayecto) {
        LocalDateTime objetivo;

        formulario.setOrigen(trayecto.getOrigenNombre());
        formulario.setOrigenLat(trayecto.getOrigenLat());
        formulario.setOrigenLon(trayecto.getOrigenLon());
        formulario.setDestino(trayecto.getDestinoNombre());
        formulario.setDestinoLat(trayecto.getDestinoLat());
        formulario.setDestinoLon(trayecto.getDestinoLon());
        if (formulario.getLlegada() == null) {
            objetivo = LocalDateTime.now(reloj).with(trayecto.getHoraObjetivo());
            if (objetivo.isBefore(LocalDateTime.now(reloj))) {
                objetivo = objetivo.plusDays(1);
            }
            formulario.setLlegada(objetivo);
        }
    }

    private String csrfGoogle(HttpSession sesion) {
        String valor = (String) sesion.getAttribute(GOOGLE_CSRF);
        if (valor == null) {
            valor = custodiaGoogle.nuevoIdentificador();
            sesion.setAttribute(GOOGLE_CSRF, valor);
        }
        return valor;
    }
}
