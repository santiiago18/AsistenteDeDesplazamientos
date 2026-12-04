package com.miapp.movilidad.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "tramo_trayecto", uniqueConstraints = @UniqueConstraint(
        name = "uk_tramo_trayecto_orden", columnNames = {"trayecto_id", "orden"}))
public class TramoTrayecto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trayecto_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tramo_trayecto"))
    private Trayecto trayecto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "linea_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tramo_linea"))
    private LineaTransporte lineaTransporte;

    @Column(nullable = false)
    private Integer orden;

    @Column(nullable = false)
    private Integer minutosTransbordo;

    protected TramoTrayecto() {
    }

    public TramoTrayecto(Trayecto trayecto, LineaTransporte lineaTransporte, Integer orden, Integer minutosTransbordo) {
        this.trayecto = trayecto;
        this.lineaTransporte = lineaTransporte;
        this.orden = orden;
        this.minutosTransbordo = minutosTransbordo;
    }

    public void actualizar(LineaTransporte lineaTransporte, Integer orden, Integer minutosTransbordo) {
        this.lineaTransporte = lineaTransporte;
        this.orden = orden;
        this.minutosTransbordo = minutosTransbordo;
    }

    public Long getId() {
        return id;
    }

    public Trayecto getTrayecto() {
        return trayecto;
    }

    public LineaTransporte getLineaTransporte() {
        return lineaTransporte;
    }

    public Integer getOrden() {
        return orden;
    }

    public Integer getMinutosTransbordo() {
        return minutosTransbordo;
    }
}
