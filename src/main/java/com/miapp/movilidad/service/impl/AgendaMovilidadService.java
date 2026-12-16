package com.miapp.movilidad.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import com.miapp.movilidad.dto.CitaFormulario;
import com.miapp.movilidad.dto.PlanTrayecto;
import com.miapp.movilidad.model.CitaMovilidad;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.repository.CitaMovilidadRepository;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.RegistroNoEncontradoException;
import com.miapp.movilidad.service.TrayectoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgendaMovilidadService {
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final int HORIZONTE_DIAS = 31;
    private final CitaMovilidadRepository citas;
    private final TrayectoService trayectos;
    private final PlanificadorService planificador;
    private final Clock reloj;

    public AgendaMovilidadService(CitaMovilidadRepository citas, TrayectoService trayectos,
                                    PlanificadorService planificador, Clock reloj) {
        this.citas = citas;
        this.trayectos = trayectos;
        this.planificador = planificador;
        this.reloj = reloj;
    }

    public List<CitaMovilidad> listar(LocalDate desde, LocalDate hasta) {
        return citas.findByInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(desde.atStartOfDay(), hasta.atStartOfDay());
    }

    public List<CitaMovilidad> listarDelUsuario(Long usuarioId, LocalDate desde, LocalDate hasta) {
        return citas.findByTrayectoUsuarioIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
                usuarioId, desde.atStartOfDay(), hasta.atStartOfDay());
    }

    public CitaMovilidad obtener(Long id) {
        return citas.findConTrayectoById(id).orElseThrow(() -> new RegistroNoEncontradoException("La cita"));
    }

    @Transactional
    public Long guardar(CitaFormulario formulario) {
        String titulo;
        LocalDateTime ahora;
        LocalDateTime inicio;
        Trayecto trayecto;
        CitaMovilidad cita;

        titulo = ValidacionDatos.textoObligatorio("titulo", formulario.getTitulo(), 120);
        ahora = LocalDateTime.now(reloj);
        inicio = formulario.getInicio();
        if (inicio == null || !inicio.isAfter(ahora) || inicio.isAfter(ahora.plusDays(HORIZONTE_DIAS))) {
            throw new DatoIncorrectoException("inicio", "Selecciona una fecha futura dentro de los próximos 31 días.");
        }
        if (formulario.getTrayectoId() == null) {
            throw new DatoIncorrectoException("trayectoId", "Selecciona el trayecto que lleva al destino.");
        }
        trayecto = trayectos.obtener(formulario.getTrayectoId());
        cita = citas.save(new CitaMovilidad(titulo, inicio, trayecto));
        return cita.getId();
    }

    @Transactional
    public void eliminar(Long id) {
        citas.delete(obtener(id));
    }

    public PlanTrayecto consultarPlan(CitaMovilidad cita) {
        LocalDateTime consulta;
        LocalDateTime comienzoDia;

        consulta = LocalDateTime.now(reloj);
        comienzoDia = cita.getInicio().toLocalDate().atStartOfDay();
        if (consulta.isBefore(comienzoDia)) {
            consulta = comienzoDia;
        }
        return planificador.planificarPara(cita.getTrayecto().getId(), cita.getInicio(), consulta);
    }

    @Transactional
    public void preparar(CitaMovilidad cita) {
        CitaMovilidad persistida;
        PlanTrayecto plan;
        String resumen;

        persistida = obtener(cita.getId());
        plan = consultarPlan(persistida);
        resumen = plan.getMotivo();
        if (plan.getRecomendada().isATiempo()) {
            resumen = "Sal antes del " + plan.getRecomendada().getSalidaLimite().format(HORA)
                    + " por " + plan.getRecomendada().getTrayecto().getNombre() + ".";
        }
        persistida.guardarResumen(resumen);
    }
}
