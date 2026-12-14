package com.miapp.movilidad.config;

import java.io.IOException;
import java.time.Clock;
import com.miapp.movilidad.repository.gtfs.DescargaGtfsRepository;
import com.miapp.movilidad.repository.gtfs.RedGtfs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.gtfs.actualizacion-automatica", havingValue = "true", matchIfMissing = true)
public class ActualizacionTransporte {
    private static final Logger LOG = LoggerFactory.getLogger(ActualizacionTransporte.class);
    private final DescargaGtfsRepository descargas;
    private final Clock reloj;

    public ActualizacionTransporte(DescargaGtfsRepository descargas, Clock reloj) {
        this.descargas = descargas;
        this.reloj = reloj;
    }

    @Scheduled(initialDelayString = "PT10S", fixedDelayString = "PT6H")
    public void actualizarRedes() {
        for (RedGtfs red : RedGtfs.values()) {
            try {
                descargas.actualizarSiAntiguo(red, reloj.instant());
            } catch (IOException excepcion) {
                LOG.warn("No se pudo actualizar {}. {}", red.getEtiqueta(), excepcion.getMessage());
            }
        }
    }
}
