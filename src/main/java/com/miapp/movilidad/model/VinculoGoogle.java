package com.miapp.movilidad.model;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "vinculo_google_calendar", indexes = @Index(name = "idx_google_proxima", columnList = "proxima"))
public class VinculoGoogle {
    @Id
    @Column(length = 43)
    private String id;
    @Column(name = "usuario_id", unique = true)
    private Long usuarioId;
    @Column(nullable = false, length = 2048)
    private String credencial;
    @Lob
    @Column
    private String agenda;
    @Column(length = 2048)
    private String origen;
    @Column(nullable = false)
    private Instant vence;
    @Column(nullable = false)
    private Instant proxima;
    private Instant sincronizada;
    @Column(nullable = false)
    private boolean reautorizar;
    @Column(nullable = false)
    private boolean permisoEscritura;
    @Column(length = 180)
    private String aviso;
    @Version
    private long version;

    protected VinculoGoogle() {
    }

    public VinculoGoogle(String id, String credencial, Instant ahora, Instant vence) {
        this.id = id;
        this.credencial = credencial;
        proxima = ahora;
        this.vence = vence;
    }

    public void sincronizar(String agenda, Instant ahora, Instant proxima) {
        this.agenda = agenda;
        this.proxima = proxima;
        sincronizada = ahora;
        reautorizar = false;
        aviso = null;
    }

    public void registrarFallo(String aviso, boolean reautorizar, Instant proxima) {
        this.aviso = aviso;
        this.reautorizar = reautorizar;
        this.proxima = proxima;
    }

    public void guardarOrigen(String origen) { this.origen = origen; }
    public void concederPermisoEscritura() { permisoEscritura = true; }
    public void renovarCredencial(String cifrada) { credencial = cifrada; }
    public String getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public void asignarUsuario(Long usuarioId) { this.usuarioId = usuarioId; }
    public String getCredencial() { return credencial; }
    public String getAgenda() { return agenda; }
    public Instant getVence() { return vence; }
    public Instant getSincronizada() { return sincronizada; }
    public boolean isReautorizar() { return reautorizar; }
    public boolean tienePermisoEscritura() { return permisoEscritura; }
    public String getAviso() { return aviso; }
    public String getOrigen() { return origen; }
}
