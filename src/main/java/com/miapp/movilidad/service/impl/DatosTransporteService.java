package com.miapp.movilidad.service.impl;

import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.miapp.movilidad.repository.gtfs.DescargaGtfsRepository;
import com.miapp.movilidad.repository.gtfs.RedGtfs;
import com.miapp.movilidad.service.OperacionTrayectoException;

@Service
public class DatosTransporteService {
    private static final Logger LOG = LoggerFactory.getLogger(DatosTransporteService.class);
    private final DescargaGtfsRepository descargas;

    public DatosTransporteService(DescargaGtfsRepository descargas) {
        this.descargas = descargas;
    }

    public void actualizar(RedGtfs red) {
        try {
            descargas.actualizar(red);
        } catch (IOException excepcion) {
            LOG.warn("No se pudo actualizar el GTFS de {}.", red, excepcion);
            throw new OperacionTrayectoException("No se pudo actualizar " + red.getEtiqueta()
                    + ". La copia disponible sigue en uso.", excepcion);
        }
    }
}
