package com.miapp.movilidad.repository;

import com.miapp.movilidad.dto.TraficoDTO;
import com.miapp.movilidad.model.Trayecto;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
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

    public TraficoDTO consultar(Double latOrigen, Double lonOrigen, Double latDestino, Double lonDestino,
                                LocalDateTime salida) {
        if (clave.isBlank()) return null;
        String departAt = salida.atZone(ZoneId.of("Europe/Madrid")).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        return cliente.get().uri(url + "/{latOrigen},{lonOrigen}:{latDestino},{lonDestino}/json"
                        + "?traffic=true&departAt={salida}&key={clave}",
                latOrigen, lonOrigen, latDestino, lonDestino, departAt, clave)
                .retrieve().body(TraficoDTO.class);
    }

    public boolean configurado() { return !clave.isBlank(); }
}
