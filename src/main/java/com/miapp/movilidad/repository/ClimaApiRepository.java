package com.miapp.movilidad.repository;

import com.miapp.movilidad.dto.ClimaDTO;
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
}
