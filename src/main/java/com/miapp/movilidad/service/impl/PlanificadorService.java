package com.miapp.movilidad.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.miapp.movilidad.dto.AprendizajeTrayecto;
import com.miapp.movilidad.dto.OpcionPlan;
import com.miapp.movilidad.dto.PasoPlan;
import com.miapp.movilidad.dto.PlanTrayecto;
import com.miapp.movilidad.model.EjecucionMonitoreo;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.repository.EjecucionMonitoreoRepository;
import com.miapp.movilidad.repository.TrayectoRepository;
import com.miapp.movilidad.service.RegistroNoEncontradoException;
import com.miapp.movilidad.service.ViajeRealService;

@Service
public class PlanificadorService {
    private static final int MAX_ALTERNATIVAS = 8;
    private static final int VIGENCIA_MINUTOS = 45;
    private static final int VENTANA_PREVISION_HORAS = 3;

    private final TrayectoRepository trayectos;
    private final EjecucionMonitoreoRepository monitoreos;
    private final ViajeRealService viajes;
    private final CalculadorItinerario itinerarios;
    private final HorariosOficiales horariosOficiales;
    private final Clock reloj;

    public PlanificadorService(TrayectoRepository trayectos, EjecucionMonitoreoRepository monitoreos,
                               ViajeRealService viajes, CalculadorItinerario itinerarios,
                               HorariosOficiales horariosOficiales, Clock reloj) {
        this.trayectos = trayectos;
        this.monitoreos = monitoreos;
        this.viajes = viajes;
        this.itinerarios = itinerarios;
        this.horariosOficiales = horariosOficiales;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public PlanTrayecto planificar(Long trayectoId, LocalDate fecha, LocalDateTime consulta,
                                   int retrasoSimulado, boolean simulacion) {
        Trayecto principal;
        LocalDateTime objetivo;
        principal = trayectos.findConDetalleById(trayectoId)
                .orElseThrow(() -> new RegistroNoEncontradoException("El trayecto"));
        objetivo = fecha.atTime(principal.getHoraObjetivo());
        return construirPlan(principal, objetivo, consulta, retrasoSimulado, simulacion);
    }

    @Transactional(readOnly = true)
    public PlanTrayecto planificarPara(Long trayectoId, LocalDateTime objetivo, LocalDateTime consulta) {
        Trayecto principal;

        principal = trayectos.findConDetalleById(trayectoId)
                .orElseThrow(() -> new RegistroNoEncontradoException("El trayecto"));
        return construirPlan(principal, objetivo, consulta, 0, false);
    }

    private PlanTrayecto construirPlan(Trayecto principal, LocalDateTime objetivo, LocalDateTime consulta,
                                      int retrasoSimulado, boolean simulacion) {
        List<OpcionPlan> opciones;
        OpcionPlan preferida;
        String motivo;

        opciones = prepararOpciones(principal, objetivo, consulta, retrasoSimulado, simulacion);
        preferida = elegirOpcion(opciones);
        motivo = explicarEleccion(opciones.get(0), preferida);
        return new PlanTrayecto(objetivo, consulta, opciones, preferida, motivo);
    }

    private List<OpcionPlan> prepararOpciones(Trayecto principal, LocalDateTime objetivo,
                                             LocalDateTime consulta, int retrasoSimulado, boolean simulacion) {
        List<Long> alternativas;
        List<OpcionPlan> opciones;
        Trayecto alternativa;
        int indice;

        alternativas = trayectos.buscarIdsAlternativos(principal.getUsuario().getId(), principal.getId(),
                principal.getOrigenLat(), principal.getOrigenLon(), principal.getDestinoLat(),
                principal.getDestinoLon(), PageRequest.of(0, MAX_ALTERNATIVAS));
        opciones = new ArrayList<>();
        opciones.add(calcularOpcion(principal, objetivo, consulta, retrasoSimulado, simulacion));
        for (indice = 0; indice < alternativas.size(); indice++) {
            alternativa = trayectos.findConDetalleById(alternativas.get(indice)).orElse(null);
            if (alternativa != null) {
                opciones.add(calcularOpcion(alternativa, objetivo, consulta, 0, simulacion));
            }
        }
        return opciones;
    }

    private OpcionPlan calcularOpcion(Trayecto trayecto, LocalDateTime objetivo, LocalDateTime consulta,
                                     int retrasoSimulado, boolean simulacion) {
        List<List<ConexionPublicada>> horarios;
        LocalDateTime habitual;
        LocalDateTime salidaLimite;
        LocalDateTime referencia;
        EjecucionMonitoreo analisis;
        AprendizajeTrayecto aprendizaje;
        int margenCondiciones;
        int margenAprendido;
        int duracionBase;
        List<PasoPlan> pasosAhora;
        List<PasoPlan> pasos;
        LocalDateTime llegada;
        boolean aTiempo;
        boolean hayDatos;

        horarios = horariosOficiales.preparar(trayecto, objetivo.toLocalDate());
        habitual = itinerarios.calcularSalida(trayecto, horarios, objetivo, 0);
        referencia = objetivo.minusMinutes(trayecto.getMinutosBase());
        if (habitual != null) {
            referencia = habitual;
        }
        analisis = buscarAnalisis(trayecto.getId(), referencia, simulacion);
        aprendizaje = viajes.aprender(trayecto.getId(), referencia);
        duracionBase = itinerarios.calcularDuracionBase(trayecto, horarios, habitual);
        margenCondiciones = calcularMargen(analisis) + retrasoSimulado;
        margenAprendido = calcularMargenAprendido(aprendizaje, duracionBase, margenCondiciones);
        salidaLimite = itinerarios.calcularSalida(trayecto, horarios, objetivo, margenCondiciones + margenAprendido);
        pasosAhora = itinerarios.recorrer(trayecto, horarios, consulta, objetivo.toLocalDate(),
                margenCondiciones + margenAprendido);
        llegada = pasosAhora.get(pasosAhora.size() - 1).getHora();
        aTiempo = salidaLimite != null && !consulta.isAfter(salidaLimite) && llegada != null && !llegada.isAfter(objetivo);
        pasos = pasosAhora;
        if (aTiempo) {
            pasos = itinerarios.recorrer(trayecto, horarios, salidaLimite, objetivo.toLocalDate(),
                    margenCondiciones + margenAprendido);
        }
        hayDatos = analisis != null && (analisis.getRetrasoMinutos() != null || analisis.getLluviaMm() != null);
        return new OpcionPlan(trayecto, habitual, salidaLimite, llegada, aTiempo, hayDatos,
                margenCondiciones, margenAprendido, aprendizaje, pasos);
    }

    private EjecucionMonitoreo buscarAnalisis(Long trayectoId, LocalDateTime referencia, boolean simulacion) {
        LocalDateTime ahora;
        EjecucionMonitoreo analisis;

        ahora = LocalDateTime.now(reloj);
        analisis = null;
        if (!simulacion && !referencia.isBefore(ahora.minusHours(1))
                && !referencia.isAfter(ahora.plusHours(VENTANA_PREVISION_HORAS))) {
            analisis = monitoreos.findFirstByTrayectoIdAndFechaHoraGreaterThanEqualOrderByFechaHoraDescIdDesc(
                    trayectoId, ahora.minusMinutes(VIGENCIA_MINUTOS)).orElse(null);
        }
        return analisis;
    }

    private int calcularMargen(EjecucionMonitoreo analisis) {
        int margen;

        margen = 0;
        if (analisis != null) {
            if (analisis.getRetrasoMinutos() != null) {
                margen += Math.max(0, analisis.getRetrasoMinutos());
            }
            if (analisis.getLluviaMm() != null && analisis.getLluviaMm() > 0.5) {
                margen += 5;
            }
        }
        return margen;
    }

    private int calcularMargenAprendido(AprendizajeTrayecto aprendizaje, int duracionBase, int condiciones) {
        int margen;
        Integer referencia;

        margen = 0;
        referencia = aprendizaje.getMediana();
        if (aprendizaje.getPercentil80() != null) {
            referencia = aprendizaje.getPercentil80();
        }
        if (referencia != null) {
            margen = Math.max(0, referencia - duracionBase - condiciones);
        }
        return margen;
    }

    private OpcionPlan elegirOpcion(List<OpcionPlan> opciones) {
        OpcionPlan elegida;
        OpcionPlan candidata;
        int indice;

        elegida = opciones.get(0);
        if (!elegida.isATiempo()) {
            for (indice = 1; indice < opciones.size(); indice++) {
                candidata = opciones.get(indice);
                if (esMejor(candidata, elegida)) {
                    elegida = candidata;
                }
            }
        }
        return elegida;
    }

    private boolean esMejor(OpcionPlan candidata, OpcionPlan actual) {
        boolean mejor;

        mejor = false;
        if (candidata.isATiempo() && !actual.isATiempo()) {
            mejor = true;
        } else if (candidata.isATiempo() == actual.isATiempo() && candidata.getLlegadaSiSales() != null) {
            mejor = actual.getLlegadaSiSales() == null
                    || candidata.getLlegadaSiSales().isBefore(actual.getLlegadaSiSales());
        }
        return mejor;
    }

    private String explicarEleccion(OpcionPlan principal, OpcionPlan recomendada) {
        String motivo;

        if (principal.isATiempo()) {
            motivo = "Tu trayecto habitual aún permite llegar a la hora.";
        } else if (recomendada.isATiempo()) {
            motivo = "El trayecto habitual ya no llega a tiempo. El plan B aún cumple tu hora de llegada.";
        } else if (recomendada.getLlegadaSiSales() == null) {
            motivo = "No hay salidas verificables para esta consulta.";
        } else {
            motivo = "Las opciones disponibles llegarían tarde. Te mostramos la llegada más temprana.";
        }
        return motivo;
    }
}
