package com.miapp.movilidad.service.impl;

import com.miapp.movilidad.dto.ClimaDTO;
import com.miapp.movilidad.repository.ClimaApiRepository;
import com.miapp.movilidad.service.ClimaService;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
public class ClimaServiceImpl implements ClimaService {
    private static final Logger LOG = LoggerFactory.getLogger(ClimaServiceImpl.class);
    private final ClimaApiRepository repositorio;

    public ClimaServiceImpl(ClimaApiRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public ClimaDTO.Actual consultar(Double latitud, Double longitud) {
        ClimaDTO respuesta;
        ClimaDTO.Actual clima;

        clima = null;
        try {
            respuesta = repositorio.consultar(latitud, longitud);
            if (respuesta != null && respuesta.getCurrent() != null
                    && respuesta.getCurrent().getTemperatura() != null
                    && respuesta.getCurrent().getPrecipitation() != null) {
                clima = respuesta.getCurrent();
            }
        } catch (RestClientException excepcion) {
            LOG.warn("Open-Meteo no pudo devolver el clima ({}).", excepcion.getClass().getSimpleName());
        }
        return clima;
    }

    @Override
    public com.miapp.movilidad.repository.ClimaApiRepository.Pronostico consultarPronostico(
            Double latitud, Double longitud, LocalDateTime desde, LocalDateTime hasta) {
        try {
            return repositorio.consultarPronostico(latitud, longitud, desde, hasta);
        } catch (RestClientException | java.time.DateTimeException excepcion) {
            LOG.warn("Open-Meteo no pudo devolver el pronóstico ({}).", excepcion.getClass().getSimpleName());
            return null;
        }
    }
}
