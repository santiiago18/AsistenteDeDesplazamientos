package com.miapp.movilidad.dto;

import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

public class BusquedaRutaFormulario {
    private String origen;
    private String destino;
    private Double origenLat;
    private Double origenLon;
    private Double destinoLat;
    private Double destinoLon;
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime llegada;
    private String enViaje;
    private Integer bajar;
    private boolean salirAhora;
    private String modo = "TRANSPORTE";

    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public String getDestino() { return destino; }
    public void setDestino(String destino) { this.destino = destino; }
    public Double getOrigenLat() { return origenLat; }
    public void setOrigenLat(Double origenLat) { this.origenLat = origenLat; }
    public Double getOrigenLon() { return origenLon; }
    public void setOrigenLon(Double origenLon) { this.origenLon = origenLon; }
    public Double getDestinoLat() { return destinoLat; }
    public void setDestinoLat(Double destinoLat) { this.destinoLat = destinoLat; }
    public Double getDestinoLon() { return destinoLon; }
    public void setDestinoLon(Double destinoLon) { this.destinoLon = destinoLon; }
    public LocalDateTime getLlegada() { return llegada; }
    public void setLlegada(LocalDateTime llegada) { this.llegada = llegada; }
    public String getEnViaje() { return enViaje; }
    public void setEnViaje(String enViaje) { this.enViaje = enViaje; }
    public Integer getBajar() { return bajar; }
    public void setBajar(Integer bajar) { this.bajar = bajar; }
    public boolean isSalirAhora() { return salirAhora; }
    public void setSalirAhora(boolean salirAhora) { this.salirAhora = salirAhora; }
    public String getModo() { return modo; }
    public void setModo(String modo) { this.modo = modo; }
}
