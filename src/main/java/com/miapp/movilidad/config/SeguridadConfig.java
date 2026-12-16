package com.miapp.movilidad.config;

import java.util.List;
import com.miapp.movilidad.security.GoogleOidcService;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

@Configuration
public class SeguridadConfig {
    @Bean
    public ClientRegistrationRepository clientesGoogle(
            @Value("${app.google-calendar.client-id}") String id,
            @Value("${app.google-calendar.client-secret}") String secreto,
            @Value("${app.google-login.redirect-uri}") String retorno) {
        if (id.isBlank() || secreto.isBlank()) return registro -> null;
        ClientRegistration google = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(id).clientSecret(secreto).scope("openid", "profile", "email")
                .redirectUri(retorno).build();
        return new InMemoryClientRegistrationRepository(List.of(google));
    }

    @Bean
    public SecurityFilterChain seguridad(HttpSecurity http, GoogleOidcService google,
            @Value("${app.google-calendar.client-id}") String id,
            @Value("${app.google-calendar.client-secret}") String secreto) throws Exception {
        http.authorizeHttpRequests(reglas -> reglas
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/manifest.webmanifest", "/sw.js", "/offline.html", "/icon.svg", "/login", "/css/**", "/js/**", "/favicon.ico", "/error",
                        "/oauth2/**", "/login/oauth2/**").permitAll()
                .requestMatchers("/usuarios/**", "/lineas/editar/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/lineas/**", "/transporte/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .exceptionHandling(errores -> errores.authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login")))
            .logout(salida -> salida.logoutSuccessUrl("/login?salida").deleteCookies("JSESSIONID", "agenda_google"));
        // CSRF y renovación de sesión permanecen activados con los valores seguros de Spring Security.
        if (!id.isBlank() && !secreto.isBlank()) {
            http.oauth2Login(login -> login.loginPage("/login")
                    .userInfoEndpoint(info -> info.oidcUserService(google))
                    .defaultSuccessUrl("/agenda/google", true)
                    .failureHandler((peticion, respuesta, error) -> {
                        String destino = "/login?error";
                        if (error instanceof org.springframework.security.oauth2.core.OAuth2AuthenticationException oauth
                                && "cuenta_existente_sin_vincular".equals(oauth.getError().getErrorCode())) {
                            destino = "/login?conflicto";
                        }
                        respuesta.sendRedirect(peticion.getContextPath() + destino);
                    }));
        }
        return http.build();
    }
}
