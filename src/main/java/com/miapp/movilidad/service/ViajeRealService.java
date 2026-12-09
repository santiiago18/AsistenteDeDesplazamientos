package com.miapp.movilidad.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.miapp.movilidad.dto.AprendizajeTrayecto;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.model.ViajeReal;
import com.miapp.movilidad.repository.TrayectoRepository;
import com.miapp.movilidad.repository.ViajeRealRepository;

@Service
public class ViajeRealService {
    private static final int MUESTRAS_MINIMAS = 3;
    private static final int MUESTRAS_PARA_FIABILIDAD = 5;
    private static final int FRANJA_MINUTOS = 60;
    private static final int PERIODO_DIAS = 60;
    private static final Duration DURACION_MAXIMA = Duration.ofHours(24);

    private final ViajeRealRepository viajes;
    private final TrayectoRepository trayectos;
    private final Clock reloj;

    public ViajeRealService(ViajeRealRepository viajes, TrayectoRepository trayectos, Clock reloj) {
        this.viajes = viajes;
        this.trayectos = trayectos;
        this.reloj = reloj;
    }

    @Transactional
    public void iniciar(Long trayectoId) {
        Trayecto trayecto;

        trayecto = bloquearTrayecto(trayectoId);
        if (viajes.findFirstByTrayectoIdAndLlegadaIsNullOrderBySalidaDesc(trayectoId).isPresent()) {
            throw new OperacionTrayectoException("Ya hay un viaje en curso para este trayecto.");
        }
        viajes.save(new ViajeReal(trayecto, reloj.instant()));
    }

    @Transactional
    public void finalizar(Long trayectoId) {
        ViajeReal viaje;
        Instant llegada;
        Duration duracion;
        int minutos;

        bloquearTrayecto(trayectoId);
        viaje = obtenerViajeEnCurso(trayectoId);
        llegada = reloj.instant();
        duracion = Duration.between(viaje.getSalida(), llegada);
        if (duracion.compareTo(Duration.ofMinutes(1)) < 0 || duracion.compareTo(DURACION_MAXIMA) > 0) {
            throw new OperacionTrayectoException(
                    "El viaje debe durar entre 1 minuto y 24 horas. Si olvidaste cerrarlo, puedes cancelarlo.");
        }
        minutos = Math.toIntExact(duracion.toMinutes());
        viaje.finalizar(llegada, minutos);
    }

    @Transactional
    public void cancelar(Long trayectoId) {
        bloquearTrayecto(trayectoId);
        viajes.delete(obtenerViajeEnCurso(trayectoId));
    }

    public Optional<ViajeReal> consultarEnCurso(Long trayectoId) {
        return viajes.findFirstByTrayectoIdAndLlegadaIsNullOrderBySalidaDesc(trayectoId);
    }

    public List<ViajeReal> consultarHistorial(Long trayectoId) {
        return viajes.findTop10ByTrayectoIdAndLlegadaIsNotNullOrderBySalidaDesc(trayectoId);
    }

    public AprendizajeTrayecto aprender(Long trayectoId, LocalDateTime salidaPrevista) {
        Instant desde;
        List<ViajeReal> recientes;
        List<Integer> duraciones;
        ViajeReal viaje;
        LocalDateTime salidaReal;
        Integer mediana;
        Integer percentil80;
        int indice;

        desde = reloj.instant().minus(Duration.ofDays(PERIODO_DIAS));
        recientes = viajes.findTop100ByTrayectoIdAndLlegadaIsNotNullAndSalidaGreaterThanEqualOrderBySalidaDesc(
                trayectoId, desde);
        duraciones = new ArrayList<>();
        for (indice = 0; indice < recientes.size(); indice++) {
            viaje = recientes.get(indice);
            salidaReal = LocalDateTime.ofInstant(viaje.getSalida(), reloj.getZone());
            if (esComparable(salidaReal, salidaPrevista)) {
                duraciones.add(viaje.getDuracionMinutos());
            }
        }
        mediana = null;
        percentil80 = null;
        if (duraciones.size() >= MUESTRAS_MINIMAS) {
            Collections.sort(duraciones);
            mediana = calcularMediana(duraciones);
            if (duraciones.size() >= MUESTRAS_PARA_FIABILIDAD) {
                percentil80 = duraciones.get((int) Math.ceil(duraciones.size() * 0.8) - 1);
            }
        }
        return new AprendizajeTrayecto(duraciones.size(), mediana, percentil80);
    }

    private boolean esComparable(LocalDateTime salidaReal, LocalDateTime salidaPrevista) {
        long diferencia;

        diferencia = Math.abs(Duration.between(salidaReal.toLocalTime(), salidaPrevista.toLocalTime()).toMinutes());
        return salidaReal.getDayOfWeek() == salidaPrevista.getDayOfWeek() && diferencia <= FRANJA_MINUTOS;
    }

    private int calcularMediana(List<Integer> duraciones) {
        int centro;
        int mediana;

        centro = duraciones.size() / 2;
        mediana = duraciones.get(centro);
        if (duraciones.size() % 2 == 0) {
            mediana = (int) Math.ceil((mediana + duraciones.get(centro - 1)) / 2.0);
        }
        return mediana;
    }

    private Trayecto bloquearTrayecto(Long id) {
        return trayectos.buscarParaEditar(id).orElseThrow(() -> new RegistroNoEncontradoException("El trayecto"));
    }

    private ViajeReal obtenerViajeEnCurso(Long id) {
        return consultarEnCurso(id).orElseThrow(() -> new OperacionTrayectoException("No hay ningún viaje en curso."));
    }
}
