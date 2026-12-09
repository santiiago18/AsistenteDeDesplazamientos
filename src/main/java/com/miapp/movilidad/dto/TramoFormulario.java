package com.miapp.movilidad.dto;

public class TramoFormulario {
    private Long lineaId;
    private Integer orden;
    private Integer minutosTransbordo;
    private Integer duracionMinutos;
    private String salidas;
    private String paradaNombre;
    private Double paradaLat;
    private Double paradaLon;

    public Long getLineaId() {
        return lineaId;
    }

    public void setLineaId(Long lineaId) {
        this.lineaId = lineaId;
    }

    public Integer getOrden() {
        return orden;
    }

    public void setOrden(Integer orden) {
        this.orden = orden;
    }

    public Integer getMinutosTransbordo() {
        return minutosTransbordo;
    }

    public void setMinutosTransbordo(Integer minutosTransbordo) {
        this.minutosTransbordo = minutosTransbordo;
    }

    public Integer getDuracionMinutos() {
        return duracionMinutos;
    }

    public void setDuracionMinutos(Integer duracionMinutos) {
        this.duracionMinutos = duracionMinutos;
    }

    public String getSalidas() {
        return salidas;
    }

    public void setSalidas(String salidas) {
        this.salidas = salidas;
    }

    public String getParadaNombre() {
        return paradaNombre;
    }

    public void setParadaNombre(String paradaNombre) {
        this.paradaNombre = paradaNombre;
    }

    public Double getParadaLat() {
        return paradaLat;
    }

    public void setParadaLat(Double paradaLat) {
        this.paradaLat = paradaLat;
    }

    public Double getParadaLon() {
        return paradaLon;
    }

    public void setParadaLon(Double paradaLon) {
        this.paradaLon = paradaLon;
    }

}
