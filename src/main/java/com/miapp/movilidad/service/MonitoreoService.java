package com.miapp.movilidad.service;

import java.util.List;
import com.miapp.movilidad.dto.EstadoTrayecto;
import com.miapp.movilidad.model.EjecucionMonitoreo;

public interface MonitoreoService {
    List<EstadoTrayecto> listarEstados(Long usuarioId);

    void analizar(Long trayectoId);

    List<EjecucionMonitoreo> consultarHistorial(Long trayectoId);
}
