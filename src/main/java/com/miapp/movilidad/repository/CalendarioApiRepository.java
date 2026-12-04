package com.miapp.movilidad.repository;

import com.miapp.movilidad.dto.CalendarioDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestClient;

@Repository
public class CalendarioApiRepository {
    private final RestClient cliente;
    private final String url;

    public CalendarioApiRepository(RestClient cliente, @Value("${api.nager.url}") String url) {
        this.cliente = cliente;
        this.url = url;
    }

    public CalendarioDTO[] consultar(int anio) {
        CalendarioDTO[] respuesta;

        respuesta = cliente.get().uri(url + "/{anio}/ES", anio)
                .retrieve().body(CalendarioDTO[].class);
        return respuesta;
    }
}
