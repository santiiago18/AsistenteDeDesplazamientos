package com.miapp.movilidad.service.impl;

import com.miapp.movilidad.dto.TraficoDTO;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.repository.TraficoApiRepository;
import com.miapp.movilidad.service.TraficoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import java.time.LocalDateTime;

@Service
public class TraficoServiceImpl implements TraficoService {
    private static final Logger LOG = LoggerFactory.getLogger(TraficoServiceImpl.class);
    private final TraficoApiRepository repositorio;

    public TraficoServiceImpl(TraficoApiRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public TraficoDTO.Resumen consultar(Trayecto trayecto) {
        TraficoDTO respuesta;
        TraficoDTO.Resumen resumen;

        resumen = null;
        try {
            respuesta = repositorio.consultar(trayecto);
            if (respuesta != null && respuesta.getRoutes() != null && !respuesta.getRoutes().isEmpty()) {
                resumen = respuesta.getRoutes().get(0).getSummary();
            }
        } catch (RestClientException excepcion) {
            LOG.warn("TomTom no pudo devolver el tráfico ({}).", excepcion.getClass().getSimpleName());
        }
        return resumen;
    }

    @Override
    public TraficoDTO.Resumen consultar(Double latOrigen, Double lonOrigen, Double latDestino, Double lonDestino,
                                        LocalDateTime salida) {
        try {
            TraficoDTO respuesta = repositorio.consultar(latOrigen, lonOrigen, latDestino, lonDestino, salida);
            return respuesta != null && respuesta.getRoutes() != null && !respuesta.getRoutes().isEmpty()
                    ? respuesta.getRoutes().get(0).getSummary() : null;
        } catch (RestClientException excepcion) {
            LOG.warn("TomTom no pudo estimar el tráfico para la ruta ({}).", excepcion.getClass().getSimpleName());
            return null;
        }
    }

    @Override
    public boolean configurado() { return repositorio.configurado(); }
}
