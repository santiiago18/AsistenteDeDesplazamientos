package com.miapp.movilidad.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.miapp.movilidad.repository.gtfs.RedGtfs;
import com.miapp.movilidad.repository.gtfs.RepositorioGtfs;
import com.miapp.movilidad.service.OperacionTrayectoException;
import com.miapp.movilidad.service.impl.DatosTransporteService;

@Controller
public class DatosTransporteController {
    private final DatosTransporteService transporte;
    private final RepositorioGtfs gtfs;
    private final Clock reloj;
    private final boolean tomtomConfigurado;
    private final boolean googleConfigurado;

    public DatosTransporteController(DatosTransporteService transporte, RepositorioGtfs gtfs, Clock reloj,
                                     @Value("${api.tomtom.key:}") String tomtomKey,
                                     @Value("${app.google-calendar.client-id:}") String googleId,
                                     @Value("${app.google-calendar.client-secret:}") String googleSecret) {
        this.transporte = transporte;
        this.gtfs = gtfs;
        this.reloj = reloj;
        this.tomtomConfigurado = tomtomKey != null && !tomtomKey.isBlank();
        this.googleConfigurado = googleId != null && !googleId.isBlank()
                && googleSecret != null && !googleSecret.isBlank();
    }

    @GetMapping("/transporte")
    public String consultar(Model modelo) {
        List<EstadoRed> estados;
        int disponibles;
        int indice;

        estados = calcularEstadosRedes();
        disponibles = 0;
        for (indice = 0; indice < estados.size(); indice++) {
            if (estados.get(indice).isDisponible()) {
                disponibles++;
            }
        }
        modelo.addAttribute("redes", RedGtfs.values());
        modelo.addAttribute("estadosRedes", estados);
        modelo.addAttribute("redesDisponibles", disponibles);
        modelo.addAttribute("redesTotales", estados.size());
        modelo.addAttribute("tomtomConfigurado", tomtomConfigurado);
        modelo.addAttribute("googleConfigurado", googleConfigurado);
        return "transporte";
    }

    @GetMapping("/api/v1/salud")
    @ResponseBody
    public Map<String, Object> saludSistema() {
        Map<String, Object> resultado;

        resultado = new LinkedHashMap<>();
        resultado.put("fechaServidor", reloj.instant().toString());
        resultado.put("openMeteo", "disponible");
        resultado.put("nagerDate", "disponible");
        resultado.put("tomtomConfigurado", tomtomConfigurado);
        resultado.put("googleConfigurado", googleConfigurado);
        resultado.put("redes", calcularEstadosRedes());
        return resultado;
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

    private List<EstadoRed> calcularEstadosRedes() {
        List<EstadoRed> lista;
        RedGtfs[] redes;
        Instant ahora;
        int indice;
        RedGtfs red;
        Path archivo;

        lista = new ArrayList<>();
        redes = RedGtfs.values();
        ahora = reloj.instant();
        for (indice = 0; indice < redes.length; indice++) {
            red = redes[indice];
            archivo = gtfs.archivo(red);
            lista.add(crearEstadoRed(red, archivo, ahora));
        }
        return lista;
    }

    private EstadoRed crearEstadoRed(RedGtfs red, Path archivo, Instant ahora) {
        Instant modificado;
        long horas;
        long dias;
        String texto;
        boolean antiguo;

        try {
            if (!Files.isRegularFile(archivo)) {
                return new EstadoRed(red, false, "Sin datos locales", false);
            }
            modificado = Files.getLastModifiedTime(archivo).toInstant();
            horas = Duration.between(modificado, ahora).toHours();
            dias = horas / 24;
            antiguo = dias >= 7;
            if (horas < 1) {
                texto = "Actualizado hace " + Math.max(1, Duration.between(modificado, ahora).toMinutes()) + " minutos";
            } else if (horas < 24) {
                texto = "Actualizado hace " + horas + (horas == 1 ? " hora" : " horas");
            } else {
                texto = "Actualizado hace " + dias + (dias == 1 ? " día" : " días");
            }
            return new EstadoRed(red, true, texto, antiguo);
        } catch (IOException excepcion) {
            return new EstadoRed(red, false, "No se pudo consultar", false);
        }
    }

    public static class EstadoRed {
        private final RedGtfs red;
        private final boolean disponible;
        private final String antiguedad;
        private final boolean antiguo;

        public EstadoRed(RedGtfs red, boolean disponible, String antiguedad, boolean antiguo) {
            this.red = red;
            this.disponible = disponible;
            this.antiguedad = antiguedad;
            this.antiguo = antiguo;
        }

        public RedGtfs getRed() {
            return red;
        }

        public boolean isDisponible() {
            return disponible;
        }

        public String getAntiguedad() {
            return antiguedad;
        }

        public boolean isAntiguo() {
            return antiguo;
        }
    }
}
