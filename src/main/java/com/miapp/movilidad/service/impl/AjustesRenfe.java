package com.miapp.movilidad.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;
import com.miapp.movilidad.repository.gtfs.PasoGtfs;
import com.miapp.movilidad.repository.gtfs.RedGtfs;
import com.miapp.movilidad.repository.gtfs.ViajeRed;
import org.springframework.stereotype.Component;

@Component
class AjustesRenfe {
    private static final int MAX_DESVIO = 10_800;
    private final Clock reloj;

    AjustesRenfe(Clock reloj) {
        this.reloj = reloj;
    }

    ViajeRuta aplicar(ViajeRuta original, Map<String, JsonNode> novedades, LocalDate fecha) {
        ViajeRed viaje;
        JsonNode datos;
        JsonNode descriptor;
        String estado;

        viaje = original.horario();
        datos = novedades.get(viaje.id());
        if (viaje.red() != RedGtfs.CERCANIAS || viaje.orientativo() || datos == null) {
            return original;
        }
        descriptor = datos.path("trip");
        if (!correspondeFecha(viaje, descriptor, fecha)) {
            return original;
        }
        estado = descriptor.path("scheduleRelationship").asText("SCHEDULED");
        if ("CANCELED".equals(estado) || "DELETED".equals(estado)) {
            return new ViajeRuta(viaje, original.paradas(), Map.of(), true, true);
        }
        if (!"SCHEDULED".equals(estado)) {
            return original;
        }
        return ajustarPasos(original, datos, fecha);
    }

    private boolean correspondeFecha(ViajeRed viaje, JsonNode descriptor, LocalDate fecha) {
        String declarada;
        String ruta;
        LocalDateTime ahora;

        declarada = descriptor.path("startDate").asText();
        ruta = descriptor.path("routeId").asText();
        ahora = LocalDateTime.now(reloj);
        if (!ruta.isBlank() && !viaje.ruta().equals(ruta)) {
            return false;
        }
        if (!declarada.isBlank()) {
            return viaje.fecha().format(DateTimeFormatter.BASIC_ISO_DATE).equals(declarada);
        }
        return viaje.fecha().equals(ahora.toLocalDate())
                || viaje.fecha().equals(ahora.toLocalDate().minusDays(1))
                && fecha.atStartOfDay().plusSeconds(viaje.llegada(viaje.pasos().get(viaje.pasos().size() - 1)))
                        .isAfter(ahora.minusHours(1));
    }

    private ViajeRuta ajustarPasos(ViajeRuta original, JsonNode datos, LocalDate fecha) {
        Map<Integer, ViajeRuta.Cambio> cambios;
        Map<Integer, JsonNode> porOrden;
        ViajeRed viaje;
        int retraso;
        int anterior;
        int llegada;
        int salida;
        JsonNode actualizacion;
        String estado;
        LocalDateTime base;

        viaje = original.horario();
        cambios = new HashMap<>();
        porOrden = ordenarActualizaciones(viaje, datos);
        retraso = limite(datos.path("delay").asInt(), 0);
        anterior = Integer.MIN_VALUE;
        base = fecha.atStartOfDay();
        if (porOrden.isEmpty() && !datos.has("delay")) {
            return original;
        }
        for (PasoGtfs paso : viaje.pasos()) {
            actualizacion = porOrden.get(paso.getOrden());
            estado = actualizacion == null ? "" : actualizacion.path("scheduleRelationship").asText();
            if ("NO_DATA".equals(estado)) {
                retraso = 0;
            }
            llegada = viaje.llegada(paso) + retraso;
            salida = viaje.salida(paso) + retraso;
            if (actualizacion != null && !"NO_DATA".equals(estado) && !"SKIPPED".equals(estado)) {
                llegada = evento(actualizacion.path("arrival"), viaje.llegada(paso), llegada, base);
                salida = evento(actualizacion.path("departure"), viaje.salida(paso),
                        viaje.salida(paso) + llegada - viaje.llegada(paso), base);
                retraso = salida - viaje.salida(paso);
            }
            llegada = Math.max(llegada, anterior);
            salida = Math.max(salida, llegada);
            cambios.put(paso.getOrden(), new ViajeRuta.Cambio(llegada, salida, "SKIPPED".equals(estado)));
            anterior = salida;
        }
        return new ViajeRuta(viaje, original.paradas(), Map.copyOf(cambios), false, true);
    }

    private Map<Integer, JsonNode> ordenarActualizaciones(ViajeRed viaje, JsonNode datos) {
        Map<Integer, JsonNode> porOrden;
        int secuencia;
        String parada;

        porOrden = new HashMap<>();
        for (JsonNode actualizacion : datos.path("stopTimeUpdate")) {
            secuencia = actualizacion.path("stopSequence").asInt(-1);
            parada = actualizacion.path("stopId").asText();
            for (PasoGtfs paso : viaje.pasos()) {
                if (secuencia == paso.getOrden() && (parada.isBlank() || parada.equals(paso.getParadaId()))
                        || secuencia < 0 && parada.equals(paso.getParadaId())) {
                    porOrden.put(paso.getOrden(), actualizacion);
                    break;
                }
            }
        }
        return porOrden;
    }

    private int evento(JsonNode evento, int previsto, int alternativo, LocalDateTime base) {
        long instante;
        long segundosLocales;
        int momento;

        instante = evento.path("time").asLong();
        momento = alternativo;
        if (instante > 0 && instante < 253_402_300_800L) {
            segundosLocales = Duration.between(base, LocalDateTime.ofInstant(Instant.ofEpochSecond(instante),
                    reloj.getZone())).getSeconds();
            momento = previsto + limite(segundosLocales - previsto, alternativo - previsto);
        } else if (evento.has("delay")) {
            momento = previsto + limite(evento.path("delay").asLong(), alternativo - previsto);
        }
        return momento;
    }

    private int limite(long retraso, int alternativo) {
        return retraso >= -MAX_DESVIO && retraso <= MAX_DESVIO ? (int) retraso : alternativo;
    }
}
