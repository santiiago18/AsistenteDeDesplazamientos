package com.miapp.movilidad.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "viaje_real", indexes = @Index(name = "idx_viaje_trayecto_salida",
        columnList = "trayecto_id, salida"))
public class ViajeReal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trayecto_id", nullable = false, foreignKey = @ForeignKey(name = "fk_viaje_real_trayecto"))
    private Trayecto trayecto;

    @Column(nullable = false)
    private Instant salida;

    private Instant llegada;

    private Integer duracionMinutos;

    protected ViajeReal() {
    }

    public ViajeReal(Trayecto trayecto, Instant salida) {
        this.trayecto = trayecto;
        this.salida = salida;
    }

    public void finalizar(Instant llegada, int duracionMinutos) {
        this.llegada = llegada;
        this.duracionMinutos = duracionMinutos;
    }

    public Instant getSalida() {
        return salida;
    }

    public Instant getLlegada() {
        return llegada;
    }

    public Integer getDuracionMinutos() {
        return duracionMinutos;
    }
}
