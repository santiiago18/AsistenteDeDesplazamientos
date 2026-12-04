package com.miapp.movilidad.service;

import com.miapp.movilidad.dto.ClimaDTO;

public interface ClimaService {
    ClimaDTO.Actual consultar(Double latitud, Double longitud);
}
