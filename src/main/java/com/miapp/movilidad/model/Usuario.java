package com.miapp.movilidad.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "usuario", uniqueConstraints = @UniqueConstraint(name = "uk_usuario_email", columnNames = "email"))
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false)
    private String email;

    @Column(name = "google_sub", unique = true)
    private String googleSub;

    @Column(name = "telegram_chat_id", unique = true)
    private Long telegramChatId;

    @Column(name = "contrasena", nullable = false)
    private String contrasenaHash;

    @Column(length = 1000)
    private String urlCalendarioIcs;

    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Trayecto> trayectos = new ArrayList<>();

    protected Usuario() {
    }

    public Usuario(String nombre, String email, String contrasenaHash, String urlCalendarioIcs) {
        this.nombre = nombre;
        this.email = email;
        this.contrasenaHash = contrasenaHash;
        this.urlCalendarioIcs = urlCalendarioIcs;
    }

    public void actualizar(String nombre, String email, String urlCalendarioIcs) {
        this.nombre = nombre;
        this.email = email;
        this.urlCalendarioIcs = urlCalendarioIcs;
    }

    public void cambiarContrasena(String contrasenaHash) {
        this.contrasenaHash = contrasenaHash;
    }

    public Long getId() {
        return id;
    }

    public String getGoogleSub() { return googleSub; }
    public Long getTelegramChatId() { return telegramChatId; }
    public void vincularTelegram(Long chatId) { this.telegramChatId = chatId; }

    public void vincularGoogle(String sub) { this.googleSub = sub; }

    public String getNombre() {
        return nombre;
    }

    public String getEmail() {
        return email;
    }

    public String getUrlCalendarioIcs() {
        return urlCalendarioIcs;
    }

    public List<Trayecto> getTrayectos() {
        return trayectos;
    }
}
