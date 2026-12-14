package com.miapp.movilidad.repository;

import com.miapp.movilidad.dto.ClimaDTO;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestClient;

@Repository
public class ClimaApiRepository {
    private final RestClient cliente;
    private final String url;

    public ClimaApiRepository(RestClient cliente, @Value("${api.openmeteo.url}") String url) {
        this.cliente = cliente;
        this.url = url;
    }

    public ClimaDTO consultar(Double latitud, Double longitud) {
        ClimaDTO respuesta;

        respuesta = cliente.get()
                .uri(url + "?latitude={lat}&longitude={lon}&current=temperature_2m,precipitation,weather_code",
                        latitud, longitud)
                .retrieve().body(ClimaDTO.class);
        return respuesta;
    }

    public Pronostico consultarPronostico(Double latitud, Double longitud, LocalDateTime desde, LocalDateTime hasta) {
        JsonNode respuesta = cliente.get()
                .uri(url + "?latitude={lat}&longitude={lon}&hourly=precipitation_probability,precipitation,weather_code"
                                + "&timezone={timezone}&forecast_days=16",
                        latitud, longitud, "Europe/Madrid")
                .retrieve().body(JsonNode.class);
        if (respuesta == null) return null;
        JsonNode hourly = respuesta.path("hourly");
        JsonNode tiempos = hourly.path("time");
        JsonNode probabilidades = hourly.path("precipitation_probability");
        JsonNode precipitaciones = hourly.path("precipitation");
        Integer maximaProbabilidad = null;
        double maximaPrecipitacion = 0;
        for (int i = 0; i < tiempos.size(); i++) {
            LocalDateTime hora = LocalDateTime.parse(tiempos.get(i).asText());
            if (hora.isBefore(desde.withMinute(0).withSecond(0).withNano(0))
                    || hora.isAfter(hasta.withMinute(0).withSecond(0).withNano(0))) continue;
            if (!probabilidades.get(i).isNull()) {
                int probabilidad = probabilidades.get(i).asInt();
                maximaProbabilidad = maximaProbabilidad == null ? probabilidad : Math.max(maximaProbabilidad, probabilidad);
            }
            if (!precipitaciones.get(i).isNull()) maximaPrecipitacion = Math.max(maximaPrecipitacion, precipitaciones.get(i).asDouble());
        }
        return maximaProbabilidad == null ? null : new Pronostico(maximaProbabilidad, maximaPrecipitacion);
    }

    public record Pronostico(int probabilidadLluvia, double precipitacionMm) { }
}
