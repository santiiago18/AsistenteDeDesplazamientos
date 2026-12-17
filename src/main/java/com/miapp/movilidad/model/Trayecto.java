package com.miapp.movilidad.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "trayecto")
public class Trayecto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 120)
    private String origenNombre;

    @Column(nullable = false)
    private Double origenLat;

    @Column(nullable = false)
    private Double origenLon;

    @Column(nullable = false, length = 120)
    private String destinoNombre;

    @Column(nullable = false)
    private Double destinoLat;

    @Column(nullable = false)
    private Double destinoLon;

    @Column(nullable = false)
    private LocalTime horaObjetivo;

    @Column(nullable = false)
    private Integer minutosBase;

    @Column(nullable = false)
    private boolean favorito;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, foreignKey = @ForeignKey(name = "fk_trayecto_usuario"))
    private Usuario usuario;

    @OneToMany(mappedBy = "trayecto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC")
    private List<TramoTrayecto> tramos = new ArrayList<>();

    @OneToMany(mappedBy = "trayecto", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EjecucionMonitoreo> monitoreos = new ArrayList<>();

    @OneToMany(mappedBy = "trayecto", cascade = CascadeType.REMOVE)
    private List<ViajeReal> viajesReales = new ArrayList<>();

    @OneToMany(mappedBy = "trayecto", cascade = CascadeType.REMOVE)
    private List<AvisoTrayecto> avisos = new ArrayList<>();

    @OneToMany(mappedBy = "trayecto", cascade = CascadeType.REMOVE)
    private List<CitaMovilidad> citas = new ArrayList<>();

    private Integer diasAviso;

    private Integer umbralAviso;

    protected Trayecto() {
    }

    public Trayecto(String nombre, String origenNombre, Double origenLat, Double origenLon, String destinoNombre, Double destinoLat, Double destinoLon, LocalTime horaObjetivo, Integer minutosBase, Usuario usuario) {
        this.nombre = nombre;
        this.origenNombre = origenNombre;
        this.origenLat = origenLat;
        this.origenLon = origenLon;
        this.destinoNombre = destinoNombre;
        this.destinoLat = destinoLat;
        this.destinoLon = destinoLon;
        this.horaObjetivo = horaObjetivo;
        this.minutosBase = minutosBase;
        this.usuario = usuario;
    }

    public void actualizar(String nombre, String origenNombre, Double origenLat, Double origenLon, String destinoNombre, Double destinoLat, Double destinoLon, LocalTime horaObjetivo, Integer minutosBase, Usuario usuario) {
        this.nombre = nombre;
        this.origenNombre = origenNombre;
        this.origenLat = origenLat;
        this.origenLon = origenLon;
        this.destinoNombre = destinoNombre;
        this.destinoLat = destinoLat;
        this.destinoLon = destinoLon;
        this.horaObjetivo = horaObjetivo;
        this.minutosBase = minutosBase;
        this.usuario = usuario;
    }

    public TramoTrayecto agregarTramo(LineaTransporte linea, Integer orden, Integer minutosTransbordo) {
        TramoTrayecto tramo;

        tramo = new TramoTrayecto(this, linea, orden, minutosTransbordo);
        tramos.add(tramo);
        return tramo;
    }

    public void eliminarTramo(TramoTrayecto tramo) {
        tramos.remove(tramo);
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getOrigenNombre() {
        return origenNombre;
    }

    public Double getOrigenLat() {
        return origenLat;
    }

    public Double getOrigenLon() {
        return origenLon;
    }

    public String getDestinoNombre() {
        return destinoNombre;
    }

    public Double getDestinoLat() {
        return destinoLat;
    }

    public Double getDestinoLon() {
        return destinoLon;
    }

    public LocalTime getHoraObjetivo() {
        return horaObjetivo;
    }

    public Integer getMinutosBase() {
        return minutosBase;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public List<TramoTrayecto> getTramos() {
        return tramos;
    }

    public List<EjecucionMonitoreo> getMonitoreos() {
        return monitoreos;
    }

    public void configurarAvisos(int diasAviso, int umbralAviso) {
        this.diasAviso = diasAviso;
        this.umbralAviso = umbralAviso;
    }

    public Integer getDiasAviso() {
        return diasAviso;
    }

    public Integer getUmbralAviso() {
        return umbralAviso;
    }

    public boolean isFavorito() {
        return favorito;
    }

    public void setFavorito(boolean favorito) {
        this.favorito = favorito;
    }
}
