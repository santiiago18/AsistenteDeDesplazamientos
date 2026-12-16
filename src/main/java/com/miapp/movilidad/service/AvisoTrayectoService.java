package com.miapp.movilidad.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.miapp.movilidad.dto.OpcionPlan;
import com.miapp.movilidad.dto.PlanTrayecto;
import com.miapp.movilidad.model.AvisoTrayecto;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.repository.AvisoTrayectoRepository;
import com.miapp.movilidad.repository.TrayectoRepository;

@Service
public class AvisoTrayectoService {
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private final AvisoTrayectoRepository avisos;
    private final TrayectoRepository trayectos;
    private final Clock reloj;

    public AvisoTrayectoService(AvisoTrayectoRepository avisos, TrayectoRepository trayectos, Clock reloj) {
        this.avisos = avisos;
        this.trayectos = trayectos;
        this.reloj = reloj;
    }

    @Transactional
    public void configurar(Long id, List<Integer> dias, int umbral) {
        Trayecto trayecto;
        int mascara;
        int dia;
        int indice;

        if (umbral < 5 || umbral > 120 || dias.size() > 7) {
            throw new OperacionTrayectoException("Elige hasta siete días y un margen de 5 a 120 minutos.");
        }
        mascara = 0;
        for (indice = 0; indice < dias.size(); indice++) {
            dia = dias.get(indice);
            if (dia < 1 || dia > 7) {
                throw new OperacionTrayectoException("Selecciona días de la semana válidos.");
            }
            mascara |= 1 << (dia - 1);
        }
        trayecto = bloquearTrayecto(id);
        if (!Objects.equals(trayecto.getDiasAviso(), mascara) || !Objects.equals(trayecto.getUmbralAviso(), umbral)) {
            trayecto.configurarAvisos(mascara, umbral);
            avisos.resolverDesde(id, LocalDate.now(reloj));
        }
    }

    public boolean estaProgramado(Trayecto trayecto, DayOfWeek dia) {
        return trayecto.getDiasAviso() != null && (trayecto.getDiasAviso() & (1 << (dia.getValue() - 1))) != 0;
    }

    public List<AvisoTrayecto> pendientes(Long usuarioId) {
        return avisos.findTop20ByTrayectoUsuarioIdAndLeidoFalseAndFechaObjetivoGreaterThanEqualOrderByActualizadoDesc(usuarioId, LocalDate.now(reloj));
    }

    @Transactional
    public void marcarLeido(Long avisoId) {
        AvisoTrayecto aviso;
        Long trayectoId;

        trayectoId = avisos.buscarTrayectoId(avisoId).orElseThrow(() -> new RegistroNoEncontradoException("El aviso"));
        bloquearTrayecto(trayectoId);
        aviso = avisos.findById(avisoId).orElseThrow(() -> new RegistroNoEncontradoException("El aviso"));
        aviso.marcarLeido();
    }

    @Transactional
    public void comprobar(Long trayectoId, PlanTrayecto plan) {
        Trayecto trayecto;
        LocalDateTime objetivo;
        Optional<AvisoTrayecto> existente;
        String mensaje;

        trayecto = bloquearTrayecto(trayectoId);
        objetivo = plan.getObjetivo();
        if (estaProgramado(trayecto, objetivo.getDayOfWeek()) && objetivo.isAfter(plan.getConsulta())) {
            mensaje = redactar(plan, trayecto.getUmbralAviso());
            existente = avisos.findByTrayectoIdAndFechaObjetivo(trayectoId, objetivo.toLocalDate());
            if (mensaje == null) {
                existente.ifPresent(AvisoTrayecto::resolver);
            } else if (existente.isPresent()) {
                existente.get().actualizar(plan.getConsulta(), mensaje);
            } else {
                avisos.save(new AvisoTrayecto(trayecto, objetivo.toLocalDate(), plan.getConsulta(), mensaje));
            }
        }
    }

    private String redactar(PlanTrayecto plan, Integer umbral) {
        OpcionPlan principal;
        OpcionPlan recomendada;
        String mensaje;
        long minutos;

        principal = plan.getOpciones().get(0);
        recomendada = plan.getRecomendada();
        mensaje = null;
        if (!principal.isATiempo() && (principal.getSalidaHabitual() == null
                || !plan.getConsulta().isBefore(principal.getSalidaHabitual().minusMinutes(90)))) {
            if (recomendada.isATiempo()) {
                mensaje = "Usa " + recomendada.getTrayecto().getNombre() + " y sal antes del "
                        + recomendada.getSalidaLimite().format(HORA) + ".";
            } else {
                mensaje = "Según los horarios y estimaciones disponibles, ya no llegarías a tiempo.";
            }
        } else if (umbral != null && principal.getSalidaHabitual() != null && principal.getSalidaLimite() != null) {
            minutos = Duration.between(principal.getSalidaLimite(), principal.getSalidaHabitual()).toMinutes();
            if (minutos >= umbral) {
                mensaje = "Sal " + minutos + " min antes de lo habitual. Hora límite: "
                        + principal.getSalidaLimite().format(HORA) + ".";
            }
        }
        return mensaje;
    }

    private Trayecto bloquearTrayecto(Long id) {
        return trayectos.buscarParaEditar(id).orElseThrow(() -> new RegistroNoEncontradoException("El trayecto"));
    }
}
