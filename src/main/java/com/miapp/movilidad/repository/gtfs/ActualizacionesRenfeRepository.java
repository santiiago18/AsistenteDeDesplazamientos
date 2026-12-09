package com.miapp.movilidad.repository.gtfs;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Repository
public class ActualizacionesRenfeRepository {
    public static final String FUENTE = "https://data.renfe.com/es/dataset/horarios-viaje-cercanias";
    private static final String DATOS = "https://gtfsrt.renfe.com/trip_updates.json";
    private static final Logger LOG = LoggerFactory.getLogger(ActualizacionesRenfeRepository.class);
    private final RestClient cliente;
    private final Clock reloj;
    private Instant ultimaConsulta = Instant.EPOCH;
    private Instant timestamp = Instant.EPOCH;
    private Map<String, JsonNode> viajes = Map.of();

    public ActualizacionesRenfeRepository(RestClient cliente, Clock reloj) {
        this.cliente = cliente;
        this.reloj = reloj;
    }

    public synchronized Map<String, JsonNode> consultar() {
        Instant ahora;

        ahora = reloj.instant();
        if (!ahora.isBefore(ultimaConsulta.plusSeconds(45))) {
            ultimaConsulta = ahora;
            actualizar(ahora);
        }
        if (vigente(ahora, timestamp)) {
            return viajes;
        }
        return Map.of();
    }

    private void actualizar(Instant ahora) {
        JsonNode datos;
        long segundos;
        Instant fecha;
        Map<String, JsonNode> recibidos;
        JsonNode actualizacion;
        String id;

        try {
            datos = cliente.get().uri(DATOS).retrieve().body(JsonNode.class);
            if (datos != null) {
                segundos = datos.path("header").path("timestamp").asLong();
                if (Math.abs(ahora.getEpochSecond() - segundos) <= 180) {
                    fecha = Instant.ofEpochSecond(segundos);
                    recibidos = new HashMap<>();
                    for (JsonNode entidad : datos.path("entity")) {
                        actualizacion = entidad.path("tripUpdate");
                        id = actualizacion.path("trip").path("tripId").asText();
                        if (!id.isBlank() && !entidad.path("isDeleted").asBoolean()) {
                            recibidos.put(id, actualizacion);
                        }
                    }
                    timestamp = fecha;
                    viajes = Map.copyOf(recibidos);
                }
            }
        } catch (RestClientException excepcion) {
            LOG.warn("No se pudo consultar la actualización de horarios de Renfe: {}", excepcion.getMessage());
        }
    }

    private boolean vigente(Instant ahora, Instant muestra) {
        return Math.abs(ahora.getEpochSecond() - muestra.getEpochSecond()) <= 180;
    }
}
