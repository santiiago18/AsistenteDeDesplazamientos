package com.miapp.movilidad.security;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

@Service
public class GoogleOidcService implements OAuth2UserService<OidcUserRequest, OidcUser> {
    private final OidcUserService delegado = new OidcUserService();
    private final CuentaGoogleService cuentas;
    private final Set<String> administradores;

    public GoogleOidcService(CuentaGoogleService cuentas, @Value("${app.seguridad.admin-google-subs:}") String admins) {
        this.cuentas = cuentas;
        administradores = Arrays.stream(admins.split(",")).map(String::strip)
                .filter(valor -> !valor.isEmpty()).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public OidcUser loadUser(OidcUserRequest peticion) throws OAuth2AuthenticationException {
        OidcUser google = delegado.loadUser(peticion);
        try {
            cuentas.registrar(google);
        } catch (DataIntegrityViolationException excepcion) {
            throw new OAuth2AuthenticationException("cuenta_en_conflicto");
        }
        var autoridades = new HashSet<org.springframework.security.core.GrantedAuthority>(google.getAuthorities());
        autoridades.add(new SimpleGrantedAuthority("ROLE_USER"));
        if (administradores.contains(google.getSubject())) autoridades.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        return new DefaultOidcUser(autoridades, google.getIdToken(), google.getUserInfo());
    }
}
