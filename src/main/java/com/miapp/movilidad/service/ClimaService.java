package com.miapp.movilidad.service;

import com.miapp.movilidad.dto.ClimaDTO;
import java.time.LocalDateTime;
import com.miapp.movilidad.repository.ClimaApiRepository;

public interface ClimaService {
    ClimaDTO.Actual consultar(Double latitud, Double longitud);
    ClimaApiRepository.Pronostico consultarPronostico(Double latitud, Double longitud, LocalDateTime desde, LocalDateTime hasta);
}
