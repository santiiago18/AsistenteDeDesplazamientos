package com.miapp.movilidad.service;

import com.miapp.movilidad.dto.TraficoDTO;
import com.miapp.movilidad.model.Trayecto;
import java.time.LocalDateTime;

public interface TraficoService {
    TraficoDTO.Resumen consultar(Trayecto trayecto);
    TraficoDTO.Resumen consultar(Double latOrigen, Double lonOrigen, Double latDestino, Double lonDestino, LocalDateTime salida);
    boolean configurado();
}
