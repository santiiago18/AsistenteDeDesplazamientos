package com.miapp.movilidad.model;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "cita_movilidad", indexes = @Index(name = "idx_cita_inicio", columnList = "inicio"))
public class CitaMovilidad {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(length = 350)
    private String resumen;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trayecto_id", nullable = false)
    private Trayecto trayecto;

    protected CitaMovilidad() {
    }

    public CitaMovilidad(String titulo, LocalDateTime inicio, Trayecto trayecto) {
        this.titulo = titulo;
        this.inicio = inicio;
        this.trayecto = trayecto;
    }

    public void guardarResumen(String resumen) {
        this.resumen = resumen;
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public String getResumen() {
        return resumen;
    }

    public Trayecto getTrayecto() {
        return trayecto;
    }
}
