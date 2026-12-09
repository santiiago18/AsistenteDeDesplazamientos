package com.miapp.movilidad.dto;

import java.time.LocalDateTime;
import java.util.List;
import com.miapp.movilidad.model.Trayecto;

public class OpcionPlan {
    private final Trayecto trayecto;
    private final LocalDateTime salidaHabitual;
    private final LocalDateTime salidaLimite;
    private final LocalDateTime llegadaSiSales;
    private final boolean aTiempo;
    private final boolean datosRecientes;
    private final int margenCondiciones;
    private final int margenAprendido;
    private final AprendizajeTrayecto aprendizaje;
    private final List<PasoPlan> pasos;

    public OpcionPlan(Trayecto trayecto, LocalDateTime salidaHabitual, LocalDateTime salidaLimite,
                      LocalDateTime llegadaSiSales, boolean aTiempo, boolean datosRecientes,
                      int margenCondiciones, int margenAprendido, AprendizajeTrayecto aprendizaje,
                      List<PasoPlan> pasos) {
        this.trayecto = trayecto;
        this.salidaHabitual = salidaHabitual;
        this.salidaLimite = salidaLimite;
        this.llegadaSiSales = llegadaSiSales;
        this.aTiempo = aTiempo;
        this.datosRecientes = datosRecientes;
        this.margenCondiciones = margenCondiciones;
        this.margenAprendido = margenAprendido;
        this.aprendizaje = aprendizaje;
        this.pasos = pasos;
    }

    public Trayecto getTrayecto() {
        return trayecto;
    }

    public LocalDateTime getSalidaHabitual() {
        return salidaHabitual;
    }

    public LocalDateTime getSalidaLimite() {
        return salidaLimite;
    }

    public LocalDateTime getLlegadaSiSales() {
        return llegadaSiSales;
    }

    public boolean isATiempo() {
        return aTiempo;
    }

    public boolean isDatosRecientes() {
        return datosRecientes;
    }

    public int getMargenCondiciones() {
        return margenCondiciones;
    }

    public int getMargenAprendido() {
        return margenAprendido;
    }

    public AprendizajeTrayecto getAprendizaje() {
        return aprendizaje;
    }

    public List<PasoPlan> getPasos() {
        return pasos;
    }
}
