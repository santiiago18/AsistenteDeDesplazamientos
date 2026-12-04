package com.miapp.movilidad.service;

import com.miapp.movilidad.dto.TraficoDTO;
import com.miapp.movilidad.model.Trayecto;

public interface TraficoService {
    TraficoDTO.Resumen consultar(Trayecto trayecto);
}
