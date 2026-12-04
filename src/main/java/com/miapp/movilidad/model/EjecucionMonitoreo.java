package com.miapp.movilidad.model;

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

import java.time.LocalDateTime;

@Entity
@Table(name = "ejecucion_monitoreo", indexes = @Index(
        name = "ix_monitoreo_trayecto_fecha", columnList = "trayecto_id, fecha_hora, id"))
public class EjecucionMonitoreo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    private Integer tiempoRealMinutos;

    private Integer retrasoMinutos;

    private Double temperatura;

    private Double lluviaMm;

    private Boolean esDiaNoLectivo;

    @Column(nullable = false)
    private Boolean alertaGenerada;

    @Column(nullable = false, length = 500)
    private String mensajeRecomendacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trayecto_id", nullable = false, foreignKey = @ForeignKey(name = "fk_monitoreo_trayecto"))
    private Trayecto trayecto;

    protected EjecucionMonitoreo() {
    }

    public EjecucionMonitoreo(LocalDateTime fechaHora, Integer tiempoRealMinutos, Integer retrasoMinutos, Double temperatura, Double lluviaMm, Boolean esDiaNoLectivo, Boolean alertaGenerada, String mensajeRecomendacion, Trayecto trayecto) {
        this.fechaHora = fechaHora;
        this.tiempoRealMinutos = tiempoRealMinutos;
        this.retrasoMinutos = retrasoMinutos;
        this.temperatura = temperatura;
        this.lluviaMm = lluviaMm;
        this.esDiaNoLectivo = esDiaNoLectivo;
        this.alertaGenerada = alertaGenerada;
        this.mensajeRecomendacion = mensajeRecomendacion;
        this.trayecto = trayecto;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public Integer getTiempoRealMinutos() {
        return tiempoRealMinutos;
    }

    public Integer getRetrasoMinutos() {
        return retrasoMinutos;
    }

    public Double getTemperatura() {
        return temperatura;
    }

    public Double getLluviaMm() {
        return lluviaMm;
    }

    public Boolean getEsDiaNoLectivo() {
        return esDiaNoLectivo;
    }

    public Boolean getAlertaGenerada() {
        return alertaGenerada;
    }

    public String getMensajeRecomendacion() {
        return mensajeRecomendacion;
    }

    public Trayecto getTrayecto() {
        return trayecto;
    }
}
