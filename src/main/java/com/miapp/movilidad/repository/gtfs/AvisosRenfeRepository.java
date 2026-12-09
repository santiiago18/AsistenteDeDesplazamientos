package com.miapp.movilidad.repository.gtfs;

import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import com.fasterxml.jackson.databind.JsonNode;

@Repository
public class AvisosRenfeRepository {
    public static final String FUENTE = "https://data.renfe.com/dataset/incidencias-avisos";
    private static final String DATOS = "https://gtfsrt.renfe.com/alerts.json";
    private static final Logger LOG = LoggerFactory.getLogger(AvisosRenfeRepository.class);

    private final RestClient cliente;
    private final Clock reloj;
    private Instant ultimaConsulta = Instant.EPOCH;
    private JsonNode datos;

    public AvisosRenfeRepository(RestClient cliente, Clock reloj) {
        this.cliente = cliente;
        this.reloj = reloj;
    }

    public synchronized JsonNode consultar() {
        Instant ahora;

        ahora = reloj.instant();
        if (!ahora.isBefore(ultimaConsulta.plusSeconds(90))) {
            ultimaConsulta = ahora;
            try {
                datos = cliente.get().uri(DATOS).retrieve().body(JsonNode.class);
            } catch (RestClientException excepcion) {
                datos = null;
                LOG.warn("No se pudieron consultar las incidencias de Renfe: {}", excepcion.getMessage());
            }
        }
        return datos;
    }
}
