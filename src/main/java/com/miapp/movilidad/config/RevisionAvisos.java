package com.miapp.movilidad.config;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import com.miapp.movilidad.dto.PlanTrayecto;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.repository.EjecucionMonitoreoRepository;
import com.miapp.movilidad.repository.TrayectoRepository;
import com.miapp.movilidad.service.AvisoTrayectoService;
import com.miapp.movilidad.service.MonitoreoService;
import com.miapp.movilidad.service.RegistroNoEncontradoException;
import com.miapp.movilidad.service.TrayectoService;
import com.miapp.movilidad.service.impl.PlanificadorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RevisionAvisos {
    private static final Logger LOG = LoggerFactory.getLogger(RevisionAvisos.class);
    private final TrayectoRepository registros;
    private final EjecucionMonitoreoRepository ejecuciones;
    private final TrayectoService trayectos;
    private final MonitoreoService monitoreo;
    private final PlanificadorService planificador;
    private final AvisoTrayectoService avisos;
    private final Clock reloj;

    public RevisionAvisos(TrayectoRepository registros, EjecucionMonitoreoRepository ejecuciones,
                          TrayectoService trayectos, MonitoreoService monitoreo, PlanificadorService planificador,
                          AvisoTrayectoService avisos, Clock reloj) {
        this.registros = registros;
        this.ejecuciones = ejecuciones;
        this.trayectos = trayectos;
        this.monitoreo = monitoreo;
        this.planificador = planificador;
        this.avisos = avisos;
        this.reloj = reloj;
    }

    @Scheduled(fixedDelayString = "${app.avisos.intervalo-ms:900000}", initialDelay = 30000)
    public void revisarProgramados() {
        List<Long> ids;
        int indice;
        Long id;

        ids = registros.buscarIdsConAvisos();
        for (indice = 0; indice < ids.size(); indice++) {
            id = ids.get(indice);
            try {
                revisar(id);
            } catch (RegistroNoEncontradoException | DataAccessException excepcion) {
                LOG.warn("No se pudo revisar el aviso del trayecto {}.", id, excepcion);
            }
        }
    }

    private void revisar(Long id) {
        Trayecto trayecto;
        LocalDateTime ahora;
        LocalDateTime objetivo;
        PlanTrayecto plan;
        int dias;

        trayecto = trayectos.obtener(id);
        ahora = LocalDateTime.now(reloj).withSecond(0).withNano(0);
        for (dias = 0; dias <= 1; dias++) {
            objetivo = ahora.toLocalDate().plusDays(dias).atTime(trayecto.getHoraObjetivo());
            if (avisos.estaProgramado(trayecto, objetivo.getDayOfWeek()) && objetivo.isAfter(ahora)) {
                if (!objetivo.isAfter(ahora.plusHours(3))) {
                    actualizarCondiciones(id, ahora);
                }
                plan = planificador.planificar(id, objetivo.toLocalDate(), ahora, 0, false);
                avisos.comprobar(id, plan);
            }
        }
    }

    private void actualizarCondiciones(Long id, LocalDateTime ahora) {
        if (ejecuciones.findFirstByTrayectoIdAndFechaHoraGreaterThanEqualOrderByFechaHoraDescIdDesc(
                id, ahora.minusMinutes(29)).isEmpty()) {
            monitoreo.analizar(id);
        }
    }
}
