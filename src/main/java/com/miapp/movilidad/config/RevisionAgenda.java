package com.miapp.movilidad.config;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import com.miapp.movilidad.model.CitaMovilidad;
import com.miapp.movilidad.service.RegistroNoEncontradoException;
import com.miapp.movilidad.service.impl.AgendaMovilidadService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RevisionAgenda {
    private static final Logger LOG = LoggerFactory.getLogger(RevisionAgenda.class);
    private final AgendaMovilidadService agenda;
    private final Clock reloj;

    public RevisionAgenda(AgendaMovilidadService agenda, Clock reloj) {
        this.agenda = agenda;
        this.reloj = reloj;
    }

    @Scheduled(cron = "0 0 20 * * *", zone = "${app.zona-horaria}")
    public void prepararManana() {
        LocalDate manana;
        List<CitaMovilidad> citas;

        manana = LocalDate.now(reloj).plusDays(1);
        citas = agenda.listar(manana, manana.plusDays(1));
        for (CitaMovilidad cita : citas) {
            try {
                agenda.preparar(cita);
            } catch (RegistroNoEncontradoException | DataAccessException excepcion) {
                LOG.warn("No se pudo preparar la cita {}.", cita.getId(), excepcion);
            }
        }
    }
}
