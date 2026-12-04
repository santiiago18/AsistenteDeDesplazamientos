package com.miapp.movilidad.dto;

public class TramoFormulario {
    private Long lineaId;
    private Integer orden;
    private Integer minutosTransbordo;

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
}
