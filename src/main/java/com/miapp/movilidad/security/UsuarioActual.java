package com.miapp.movilidad.security;

import com.miapp.movilidad.model.Usuario;
import com.miapp.movilidad.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

@Component
public class UsuarioActual {
    private final UsuarioRepository usuarios;

    public UsuarioActual(UsuarioRepository usuarios) { this.usuarios = usuarios; }

    public Usuario obtener() {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()
                || !(autenticacion.getPrincipal() instanceof OidcUser google)) {
            throw new AccessDeniedException("Inicia sesión con Google.");
        }
        return usuarios.findByGoogleSub(google.getSubject())
                .orElseThrow(() -> new AccessDeniedException("La cuenta ya no está disponible."));
    }

    public Long id() { return obtener().getId(); }

    public boolean administrador() {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion != null && autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ADMIN"));
    }
}
