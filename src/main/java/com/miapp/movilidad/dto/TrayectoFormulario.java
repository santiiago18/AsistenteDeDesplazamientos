package com.miapp.movilidad.dto;

import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;

public class TrayectoFormulario {
    private Long id;
    private String nombre;
    private String origenNombre;
    private Double origenLat;
    private Double origenLon;
    private String destinoNombre;
    private Double destinoLat;
    private Double destinoLon;
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaObjetivo;
    private Integer minutosBase;
    private Long usuarioId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getOrigenNombre() {
        return origenNombre;
    }

    public void setOrigenNombre(String origenNombre) {
        this.origenNombre = origenNombre;
    }

    public Double getOrigenLat() {
        return origenLat;
    }

    public void setOrigenLat(Double origenLat) {
        this.origenLat = origenLat;
    }

    public Double getOrigenLon() {
        return origenLon;
    }

    public void setOrigenLon(Double origenLon) {
        this.origenLon = origenLon;
    }

    public String getDestinoNombre() {
        return destinoNombre;
    }

    public void setDestinoNombre(String destinoNombre) {
        this.destinoNombre = destinoNombre;
    }

    public Double getDestinoLat() {
        return destinoLat;
    }

    public void setDestinoLat(Double destinoLat) {
        this.destinoLat = destinoLat;
    }

    public Double getDestinoLon() {
        return destinoLon;
    }

    public void setDestinoLon(Double destinoLon) {
        this.destinoLon = destinoLon;
    }

    public LocalTime getHoraObjetivo() {
        return horaObjetivo;
    }

    public void setHoraObjetivo(LocalTime horaObjetivo) {
        this.horaObjetivo = horaObjetivo;
    }

    public Integer getMinutosBase() {
        return minutosBase;
    }

    public void setMinutosBase(Integer minutosBase) {
        this.minutosBase = minutosBase;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }
}
