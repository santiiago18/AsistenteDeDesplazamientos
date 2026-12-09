package com.miapp.movilidad.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
@Table(name = "aviso_trayecto", uniqueConstraints = @UniqueConstraint(
        name = "uk_aviso_trayecto_fecha", columnNames = {"trayecto_id", "fecha_objetivo"}))
public class AvisoTrayecto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trayecto_id", nullable = false, foreignKey = @ForeignKey(name = "fk_aviso_trayecto"))
    private Trayecto trayecto;

    @Column(name = "fecha_objetivo", nullable = false)
    private LocalDate fechaObjetivo;

    @Column(nullable = false)
    private LocalDateTime actualizado;

    @Column(nullable = false, length = 400)
    private String mensaje;

    @Column(nullable = false)
    private boolean leido;

    @Column(nullable = false)
    private boolean resuelto;

    protected AvisoTrayecto() {
    }

    public AvisoTrayecto(Trayecto trayecto, LocalDate fechaObjetivo, LocalDateTime actualizado, String mensaje) {
        this.trayecto = trayecto;
        this.fechaObjetivo = fechaObjetivo;
        actualizar(actualizado, mensaje);
    }

    public void actualizar(LocalDateTime fechaHora, String nuevoMensaje) {
        if (resuelto || !nuevoMensaje.equals(mensaje)) {
            actualizado = fechaHora;
            mensaje = nuevoMensaje;
            leido = false;
            resuelto = false;
        }
    }

    public void marcarLeido() {
        leido = true;
    }

    public void resolver() {
        leido = true;
        resuelto = true;
    }

    public Long getId() {
        return id;
    }

    public Trayecto getTrayecto() {
        return trayecto;
    }

    public LocalDateTime getActualizado() {
        return actualizado;
    }

    public String getMensaje() {
        return mensaje;
    }
}
