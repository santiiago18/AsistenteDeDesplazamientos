package com.miapp.movilidad.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import com.fasterxml.jackson.databind.JsonNode;
import com.miapp.movilidad.model.TramoTrayecto;
import com.miapp.movilidad.repository.gtfs.AvisosRenfeRepository;
import org.springframework.stereotype.Service;

@Service
public class IncidenciasRenfeService {
    private final AvisosRenfeRepository repositorio;
    private final Clock reloj;

    public IncidenciasRenfeService(AvisosRenfeRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    public List<String> paraLineas(List<TramoTrayecto> tramos, LocalDate fecha) {
        Set<String> lineas;
        List<String> avisos;
        JsonNode entidades;
        JsonNode alerta;
        String texto;

        lineas = new LinkedHashSet<>();
        for (TramoTrayecto tramo : tramos) {
            if ("CERCANIAS".equals(tramo.getLineaTransporte().getTipo())) {
                lineas.add(tramo.getLineaTransporte().getCodigo().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", ""));
            }
        }
        avisos = new ArrayList<>();
        if (!lineas.isEmpty()) {
            entidades = avisosVigentes(fecha);
            if (entidades != null) {
                for (JsonNode entidad : entidades) {
                    alerta = entidad.path("alert");
                    if (afectaLineas(alerta, lineas) && activoDuranteFecha(alerta, fecha)) {
                        texto = traducir(alerta);
                        if (!texto.isBlank() && !avisos.contains(texto) && avisos.size() < 12) {
                            avisos.add(texto);
                        }
                    }
                }
            }
        }
        return avisos;
    }

    boolean sinServicio(String ruta, String viaje, LocalDate dia, LocalDateTime embarque) {
        JsonNode entidades;
        JsonNode alerta;
        long instante;
        boolean cancelado;

        entidades = avisosVigentes(dia);
        cancelado = false;
        instante = embarque.atZone(reloj.getZone()).toEpochSecond();
        if (entidades != null) {
            for (JsonNode entidad : entidades) {
                alerta = entidad.path("alert");
                if ("NO_SERVICE".equals(alerta.path("effect").asText())
                        && afectaExpedicion(alerta, ruta, viaje) && activo(alerta, instante, instante)) {
                    cancelado = true;
                    break;
                }
            }
        }
        return cancelado;
    }

    private JsonNode avisosVigentes(LocalDate fecha) {
        JsonNode datos;
        JsonNode entidades;
        long ahora;
        long fechaDatos;

        entidades = null;
        if (fecha.equals(LocalDate.now(reloj))) {
            datos = repositorio.consultar();
            if (datos != null) {
                ahora = reloj.instant().getEpochSecond();
                fechaDatos = datos.path("header").path("timestamp").asLong();
                if (Math.abs(ahora - fechaDatos) <= 600) {
                    entidades = datos.path("entity");
                }
            }
        }
        return entidades;
    }

    private boolean activoDuranteFecha(JsonNode alerta, LocalDate fecha) {
        long desde;
        long hasta;

        desde = Math.max(reloj.instant().getEpochSecond(), fecha.atStartOfDay(reloj.getZone()).toEpochSecond());
        hasta = fecha.plusDays(1).atStartOfDay(reloj.getZone()).toEpochSecond();
        return activo(alerta, desde, hasta);
    }

    private boolean activo(JsonNode alerta, long desde, long hasta) {
        JsonNode periodos;
        boolean vigente;

        periodos = alerta.path("activePeriod");
        vigente = periodos.isEmpty();
        for (JsonNode periodo : periodos) {
            if (periodo.path("start").asLong(0) <= hasta
                    && periodo.path("end").asLong(Instant.MAX.getEpochSecond()) >= desde) {
                vigente = true;
                break;
            }
        }
        return vigente;
    }

    private boolean afectaExpedicion(JsonNode alerta, String ruta, String viaje) {
        boolean afecta;
        String viajeAvisado;
        String rutaAvisada;

        afecta = false;
        for (JsonNode selector : alerta.path("informedEntity")) {
            viajeAvisado = selector.path("trip").path("tripId").asText();
            rutaAvisada = selector.path("routeId").asText();
            if (selector.path("stopId").asText().isEmpty() && !selector.has("directionId")
                    && ((!viajeAvisado.isEmpty() && viaje.equals(viajeAvisado))
                        || (viajeAvisado.isEmpty() && ruta.equals(rutaAvisada)))) {
                afecta = true;
                break;
            }
        }
        return afecta;
    }

    private boolean afectaLineas(JsonNode alerta, Set<String> lineas) {
        String ruta;
        String codigo;
        boolean afecta;

        afecta = false;
        for (JsonNode entidad : alerta.path("informedEntity")) {
            ruta = entidad.path("routeId").asText();
            if (ruta.matches("10T[0-9]+C[0-9]+[A-Z]?")) {
                codigo = ruta.substring(ruta.indexOf('C'));
                if (lineas.contains(codigo)
                        || codigo.endsWith("A") && lineas.contains(codigo.substring(0, codigo.length() - 1))
                        || codigo.endsWith("B") && lineas.contains(codigo.substring(0, codigo.length() - 1))) {
                    afecta = true;
                    break;
                }
            }
        }
        return afecta;
    }

    private String traducir(JsonNode alerta) {
        String texto;
        JsonNode idioma;

        texto = "";
        for (JsonNode traduccion : alerta.path("descriptionText").path("translation")) {
            idioma = traduccion.path("language");
            if ("es".equalsIgnoreCase(idioma.asText()) || texto.isBlank()) {
                texto = traduccion.path("text").asText();
            }
            if ("es".equalsIgnoreCase(idioma.asText()) && !texto.isBlank()) {
                break;
            }
        }
        return texto;
    }
}
