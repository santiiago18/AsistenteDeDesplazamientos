package com.miapp.movilidad.repository;

import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.databind.JsonNode;
import com.miapp.movilidad.dto.UbicacionTransporte;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Repository
public class CartoCiudadRepository {
    private static final Logger LOG = LoggerFactory.getLogger(CartoCiudadRepository.class);
    private final RestClient cliente;

    public CartoCiudadRepository(RestClient cliente) {
        this.cliente = cliente;
    }

    public List<UbicacionTransporte> buscar(String texto) {
        List<UbicacionTransporte> lugares;
        JsonNode respuesta;

        lugares = new ArrayList<>();
        try {
            respuesta = cliente.get().uri("https://www.cartociudad.es/geocoder/api/geocoder/candidates?q={texto}&limit=15", texto)
                    .retrieve().body(JsonNode.class);
            if (respuesta != null && respuesta.isArray()) {
                for (JsonNode candidato : respuesta) {
                    agregar(lugares, candidato);
                }
            }
        } catch (RestClientException excepcion) {
            LOG.debug("El geocodificador del IGN no está disponible.", excepcion);
        }
        return lugares;
    }

    private void agregar(List<UbicacionTransporte> lugares, JsonNode candidato) {
        String nombre;
        String municipio;
        String tipoVia;
        String numero;
        double latitud;
        double longitud;

        latitud = candidato.path("lat").asDouble(Double.NaN);
        longitud = candidato.path("lng").asDouble(Double.NaN);
        nombre = candidato.path("address").asText().strip();
        if ("28".equals(candidato.path("provinceCode").asText()) && !nombre.isBlank()
                && Double.isFinite(latitud) && Double.isFinite(longitud)) {
            municipio = candidato.path("muni").asText().strip();
            if ("portal".equals(candidato.path("type").asText())) {
                tipoVia = candidato.path("tip_via").asText().strip();
                numero = candidato.path("portalNumber").asText().strip();
                if (!numero.isBlank() && !"0".equals(numero)) {
                    nombre = (tipoVia + " " + nombre + " " + numero).strip();
                }
            }
            if (!municipio.isBlank() && !nombre.equalsIgnoreCase(municipio)) {
                nombre += " · " + municipio;
            }
            if (enProvinciaMadrid(latitud, longitud)) {
                lugares.add(new UbicacionTransporte(nombre, latitud, longitud));
            }
        }
    }

    private boolean enProvinciaMadrid(double latitud, double longitud) {
        return latitud >= 39.8 && latitud <= 41.4 && longitud >= -4.9 && longitud <= -3.0;
    }
}
