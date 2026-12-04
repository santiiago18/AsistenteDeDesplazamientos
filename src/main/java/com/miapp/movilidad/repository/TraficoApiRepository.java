package com.miapp.movilidad.repository;

import com.miapp.movilidad.dto.TraficoDTO;
import com.miapp.movilidad.model.Trayecto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestClient;

@Repository
public class TraficoApiRepository {
    private final RestClient cliente;
    private final String url;
    private final String clave;

    public TraficoApiRepository(RestClient cliente, @Value("${api.tomtom.url}") String url,
                                @Value("${api.tomtom.key}") String clave) {
        this.cliente = cliente;
        this.url = url;
        this.clave = clave;
    }

    public TraficoDTO consultar(Trayecto trayecto) {
        TraficoDTO respuesta;

        if (clave.isBlank()) {
            respuesta = null;
        } else {
            respuesta = cliente.get()
                    .uri(url + "/{latOrigen},{lonOrigen}:{latDestino},{lonDestino}/json?traffic=true&key={clave}",
                            trayecto.getOrigenLat(), trayecto.getOrigenLon(),
                            trayecto.getDestinoLat(), trayecto.getDestinoLon(), clave)
                    .retrieve().body(TraficoDTO.class);
        }
        return respuesta;
    }
}
