package com.miapp.movilidad.dto;

import java.time.LocalDateTime;

public class PasoPlan {
    private final String titulo;
    private final LocalDateTime hora;
    private final String detalle;
    private final String fuente;
    private final String urlFuente;

    public PasoPlan(String titulo, LocalDateTime hora, String detalle) {
        this(titulo, hora, detalle, null, null);
    }

    public PasoPlan(String titulo, LocalDateTime hora, String detalle, String fuente, String urlFuente) {
        this.titulo = titulo;
        this.hora = hora;
        this.detalle = detalle;
        this.fuente = fuente;
        this.urlFuente = urlFuente;
    }

    public String getTitulo() {
        return titulo;
    }

    public LocalDateTime getHora() {
        return hora;
    }

    public String getDetalle() {
        return detalle;
    }

    public String getFuente() {
        return fuente;
    }

    public String getUrlFuente() {
        return urlFuente;
    }
}
