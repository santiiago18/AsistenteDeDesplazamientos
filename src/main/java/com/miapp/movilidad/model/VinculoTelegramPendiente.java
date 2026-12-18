package com.miapp.movilidad.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="vinculo_telegram_pendiente")
public class VinculoTelegramPendiente {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=64) private String codigo;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="usuario_id", nullable=false) private Usuario usuario;
    @Column(nullable=false) private LocalDateTime caduca;
    protected VinculoTelegramPendiente() {}
    public VinculoTelegramPendiente(String codigo, Usuario usuario, LocalDateTime caduca) { this.codigo=codigo; this.usuario=usuario; this.caduca=caduca; }
    public String getCodigo(){return codigo;} public Usuario getUsuario(){return usuario;} public LocalDateTime getCaduca(){return caduca;}
    public Long getId(){return id;}
}
