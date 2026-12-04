package com.miapp.movilidad.dto;

import com.miapp.movilidad.model.EjecucionMonitoreo;
import com.miapp.movilidad.model.Trayecto;

public record EstadoTrayecto(Trayecto trayecto, EjecucionMonitoreo ultimoMonitoreo) {
}
