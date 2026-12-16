package com.miapp.movilidad.security;

import java.util.Locale;
import java.util.UUID;
import com.miapp.movilidad.model.Usuario;
import com.miapp.movilidad.repository.UsuarioRepository;
import com.miapp.movilidad.service.impl.CifradoContrasena;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CuentaGoogleService {
    private final UsuarioRepository usuarios;
    private final CifradoContrasena contrasenas;

    public CuentaGoogleService(UsuarioRepository usuarios, CifradoContrasena contrasenas) {
        this.usuarios = usuarios;
        this.contrasenas = contrasenas;
    }

    @Transactional
    public Usuario registrar(OidcUser google) {
        String sub = google.getSubject();
        String email = google.getEmail();
        if (sub == null || sub.isBlank() || sub.length() > 255 || !Boolean.TRUE.equals(google.getEmailVerified())
                || email == null || email.isBlank() || email.length() > 255) {
            throw new OAuth2AuthenticationException("identidad_google_invalida");
        }
        // El identificador estable es sub. Nunca apropiarse de una cuenta antigua por su correo.
        var existente = usuarios.findByGoogleSub(sub);
        if (existente.isPresent()) return existente.get();
        email = email.toLowerCase(Locale.ROOT);
        if (usuarios.existsByEmail(email)) {
            throw new OAuth2AuthenticationException("cuenta_existente_sin_vincular");
        }
        String nombre = google.getFullName();
        if (nombre == null || nombre.isBlank()) nombre = email;
        Usuario usuario = new Usuario(nombre.substring(0, Math.min(100, nombre.length())), email,
                contrasenas.generarHash(UUID.randomUUID().toString()), null);
        usuario.vincularGoogle(sub);
        return usuarios.saveAndFlush(usuario);
    }
}
