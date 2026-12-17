package com.miapp.movilidad.security;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import com.miapp.movilidad.config.DatosIniciales;
import com.miapp.movilidad.model.*;
import com.miapp.movilidad.repository.*;
import com.miapp.movilidad.service.GoogleCalendarException;
import com.miapp.movilidad.service.impl.AgendaGoogleService;
import com.miapp.movilidad.service.impl.CustodiaGoogle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:seguridad;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.gtfs.actualizacion-automatica=false", "app.google-calendar.client-id=cliente-pruebas",
        "app.google-calendar.client-secret=secreto-pruebas", "app.avisos.intervalo-ms=86400000"
})
@AutoConfigureMockMvc
@Transactional
class SeguridadIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;
    @Autowired TrayectoRepository trayectos;
    @Autowired CitaMovilidadRepository citas;
    @Autowired AvisoTrayectoRepository avisos;
    @Autowired VinculoGoogleRepository vinculos;
    @Autowired AgendaGoogleService agendaGoogle;
    @Autowired CuentaGoogleService cuentas;
    @Autowired CustodiaGoogle custodia;
    @Autowired Clock reloj;
    @MockitoBean DatosIniciales iniciales;
    @MockitoBean GoogleCalendarRepository google;
    @MockitoBean com.miapp.movilidad.service.impl.RutasCombinadasService rutasAutomaticas;
    Usuario ana;
    Usuario bruno;
    Trayecto propio;
    Trayecto ajeno;
    CitaMovilidad citaAjena;
    AvisoTrayecto avisoAjeno;

    @BeforeEach
    void preparar() {
        String sufijo = UUID.randomUUID().toString();
        ana = crearUsuario("Ana", "ana-" + sufijo);
        bruno = crearUsuario("Bruno", "bruno-" + sufijo);
        propio = trayectos.save(new Trayecto("Ruta privada de Ana", "Origen", 40.4, -3.7,
                "Destino", 40.5, -3.8, LocalTime.of(9, 0), 30, ana));
        ajeno = trayectos.save(new Trayecto("Ruta privada de Bruno", "Origen", 40.4, -3.7,
                "Destino", 40.5, -3.8, LocalTime.of(9, 0), 30, bruno));
        citaAjena = citas.save(new CitaMovilidad("Cita privada de Bruno", LocalDateTime.now(reloj).plusDays(1), ajeno));
        avisoAjeno = avisos.save(new AvisoTrayecto(ajeno, LocalDateTime.now(reloj).toLocalDate(),
                LocalDateTime.now(reloj), "Aviso privado de Bruno"));
    }

    private Usuario crearUsuario(String nombre, String sub) {
        Usuario usuario = new Usuario(nombre, sub + "@example.com", "hash-prueba", null);
        usuario.vincularGoogle(sub);
        return usuarios.save(usuario);
    }

    private OidcLoginRequestPostProcessor comoAna() {
        return oidcLogin().idToken(token -> token.subject(ana.getGoogleSub())
                .claim("email", ana.getEmail()).claim("email_verified", true));
    }

    private DefaultOidcUser identidad(String sub, String email, boolean verificado) {
        return new DefaultOidcUser(List.of(new SimpleGrantedAuthority("ROLE_USER")),
                OidcIdToken.withTokenValue("token-de-prueba").issuedAt(Instant.now())
                        .expiresAt(Instant.now().plusSeconds(600)).subject(sub)
                        .claim("email", email).claim("email_verified", verificado).claim("name", "Persona").build());
    }

    private void autenticarAna() {
        var principal = identidad(ana.getGoogleSub(), ana.getEmail(), true);
        SecurityContextHolder.getContext().setAuthentication(new OAuth2AuthenticationToken(principal,
                principal.getAuthorities(), "google"));
    }

    @Test
    void loginPublicoYRutasPrivadas() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("Continuar con Google")));
        for (String ruta : List.of("/", "/rutas", "/trayectos", "/agenda", "/perfil", "/agenda/google")) {
            mvc.perform(get(ruta)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        }
        mvc.perform(get("/oauth2/authorization/google")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("https://accounts.google.com/")));
        mvc.perform(get("/login/oauth2/code/google").param("code", "falso").param("state", "falso"))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void formulariosIncluyenCsrfYRechazanPostSinToken() throws Exception {
        mvc.perform(get("/trayectos/nuevo").with(comoAna())).andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")));
        mvc.perform(get("/trayectos/nuevo").with(comoAna()))
                .andExpect(content().string(containsString("<input type=\"hidden\" id=\"origenLat\"")))
                .andExpect(content().string(containsString("<input type=\"hidden\" id=\"destinoLon\"")))
                .andExpect(content().string(containsString("id=\"mapa-trayecto\"")));
        mvc.perform(get("/trayectos/editar/" + propio.getId()).with(comoAna()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"origenLat\" value=\"40.4\"")))
                .andExpect(content().string(containsString("name=\"destinoLon\" value=\"-3.8\"")));
        mvc.perform(post("/trayectos/eliminar/" + propio.getId()).with(comoAna())).andExpect(status().isForbidden());
        mvc.perform(post("/logout").with(comoAna())).andExpect(status().isForbidden());
        mvc.perform(post("/logout").with(comoAna()).with(csrf())).andExpect(redirectedUrl("/login?salida"));
    }

    @Test
    void listadosYPerfilNoMuestranDatosDeOtraCuenta() throws Exception {
        mvc.perform(get("/trayectos").with(comoAna())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ruta privada de Ana")))
                .andExpect(content().string(not(containsString("Ruta privada de Bruno"))))
                .andExpect(content().string(not(containsString("Aviso privado de Bruno"))));
        mvc.perform(get("/agenda").with(comoAna())).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Cita privada de Bruno"))))
                .andExpect(content().string(not(containsString("Ruta privada de Bruno"))));
        mvc.perform(get("/perfil").with(comoAna())).andExpect(status().isOk())
                .andExpect(content().string(containsString(ana.getEmail())))
                .andExpect(content().string(not(containsString(bruno.getEmail()))));
    }

    @Test
    void bloqueaLecturasPorIdentificadorAjeno() throws Exception {
        for (String ruta : List.of("/trayectos/editar/" + ajeno.getId(), "/trayectos/eliminar/" + ajeno.getId(),
                "/trayectos/" + ajeno.getId() + "/plan", "/trayectos/" + ajeno.getId() + "/historial",
                "/agenda/" + citaAjena.getId(), "/rutas?trayecto=" + ajeno.getId(),
                "/trayectos/nuevo?alternativaDe=" + ajeno.getId(), "/agenda?trayecto=" + ajeno.getId())) {
            mvc.perform(get(ruta).with(comoAna())).andExpect(status().isNotFound());
        }
    }

    @Test
    void bloqueaEscriturasPorIdentificadorAjeno() throws Exception {
        for (String ruta : List.of("/trayectos/eliminar/" + ajeno.getId(), "/trayectos/" + ajeno.getId() + "/analizar",
                "/trayectos/" + ajeno.getId() + "/viajes/iniciar", "/trayectos/" + ajeno.getId() + "/viajes/finalizar",
                "/trayectos/" + ajeno.getId() + "/viajes/cancelar", "/trayectos/" + ajeno.getId() + "/avisos",
                "/trayectos/" + ajeno.getId() + "/tramos", "/trayectos/" + ajeno.getId() + "/tramos/1/eliminar",
                "/agenda/" + citaAjena.getId() + "/eliminar", "/avisos/" + avisoAjeno.getId() + "/leido")) {
            mvc.perform(post(ruta).with(comoAna()).with(csrf())).andExpect(status().isNotFound());
        }
        mvc.perform(post("/trayectos/guardar").param("id", ajeno.getId().toString()).with(comoAna()).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/agenda").param("trayectoId", ajeno.getId().toString()).with(comoAna()).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/trayectos/guardar").param("id", propio.getId().toString(), ajeno.getId().toString())
                .with(comoAna()).with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void noPermiteAsignarUnTrayectoNuevoAOtraCuenta() throws Exception {
        mvc.perform(post("/trayectos/guardar").with(comoAna()).with(csrf())
                .param("nombre", "Nuevo privado").param("origenNombre", "Origen").param("destinoNombre", "Destino")
                .param("origenLat", "40.4").param("origenLon", "-3.7").param("destinoLat", "40.5")
                .param("destinoLon", "-3.8").param("horaObjetivo", "09:00").param("minutosBase", "30")
                .param("usuarioId", bruno.getId().toString())).andExpect(status().is3xxRedirection());
        assertThat(trayectos.findByUsuarioIdOrderByNombreAsc(ana.getId())).extracting(Trayecto::getNombre).contains("Nuevo privado");
        assertThat(trayectos.findByUsuarioIdOrderByNombreAsc(bruno.getId())).extracting(Trayecto::getNombre).doesNotContain("Nuevo privado");
    }

    @Test
    void administracionRestringida() throws Exception {
        mvc.perform(get("/usuarios").with(comoAna())).andExpect(status().isForbidden());
        mvc.perform(post("/lineas/guardar").with(comoAna()).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/transporte/actualizar").with(comoAna()).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/usuarios").with(comoAna().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void calendarPerteneceALaCuentaYNoALaCookie() throws Exception {
        VinculoGoogle ajenoGoogle = new VinculoGoogle(custodia.nuevoIdentificador(), "cifrado", reloj.instant(), reloj.instant().plusSeconds(600));
        ajenoGoogle.asignarUsuario(bruno.getId());
        ajenoGoogle.concederPermisoEscritura();
        vinculos.saveAndFlush(ajenoGoogle);
        when(google.configurado()).thenReturn(true);
        mvc.perform(get("/agenda/google").with(comoAna()).cookie(new jakarta.servlet.http.Cookie("agenda_google", ajenoGoogle.getId())))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Conectar Google Calendar")))
                .andExpect(content().string(not(containsString("Última sincronización"))));
        autenticarAna();
        try {
            agendaGoogle.desconectar();
            assertThat(vinculos.findById(ajenoGoogle.getId())).isPresent();
        } finally { SecurityContextHolder.clearContext(); }
    }

    @Test
    void calendarRechazaCuentaDiferenteYConectaLaPropia() {
        when(google.configurado()).thenReturn(true);
        when(google.intercambiar("codigo", "pkce")).thenReturn(new GoogleCalendarRepository.Tokens("acceso", "refresh"));
        when(google.identidad("acceso")).thenReturn(bruno.getGoogleSub(), ana.getGoogleSub());
        when(google.consultar(eq("acceso"), any(), any())).thenReturn(List.of());
        autenticarAna();
        try {
            assertThatThrownBy(() -> agendaGoogle.conectar("codigo", "pkce")).isInstanceOf(GoogleCalendarException.class);
            assertThat(vinculos.findByUsuarioId(ana.getId())).isEmpty();
            agendaGoogle.conectar("codigo", "pkce");
            var vinculo = vinculos.findByUsuarioId(ana.getId()).orElseThrow();
            assertThat(vinculo.getCredencial()).doesNotContain("refresh");
            assertThat(custodia.descifrar(vinculo.getId() + ":token", vinculo.getCredencial())).isEqualTo("refresh");
            assertThat(agendaGoogle.consultar().conectado()).isTrue();
        } finally { SecurityContextHolder.clearContext(); }
    }

    @Test
    void callbackCalendarSinEstadoValidoNoIntercambiaCodigo() throws Exception {
        mvc.perform(get("/agenda/google/callback").with(comoAna()).param("code", "falso").param("state", "falso"))
                .andExpect(redirectedUrl("/agenda/google"));
        verify(google, never()).intercambiar(any(), any());
    }

    @Test
    void registroUsaSubEstableYNoApropiaPerfilesPorEmail() {
        assertThat(cuentas.registrar(identidad(ana.getGoogleSub(), "correo-cambiado@example.com", true)).getId()).isEqualTo(ana.getId());
        assertThatThrownBy(() -> cuentas.registrar(identidad("sub-distinto", ana.getEmail(), true)))
                .isInstanceOf(OAuth2AuthenticationException.class);
        assertThatThrownBy(() -> cuentas.registrar(identidad("sin-verificar", "nuevo@example.com", false)))
                .isInstanceOf(OAuth2AuthenticationException.class);
    }

    @Test
    void primerLoginCreaUnaCuentaYLosSiguientesLaReutilizan() {
        var googleNuevo = identidad("nuevo-" + UUID.randomUUID(), "nuevo-" + UUID.randomUUID() + "@example.com", true);
        Usuario creado = cuentas.registrar(googleNuevo);
        assertThat(creado.getGoogleSub()).isEqualTo(googleNuevo.getSubject());
        assertThat(cuentas.registrar(googleNuevo).getId()).isEqualTo(creado.getId());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void falloDeCalendarPersisteNecesidadDeReconectar() {
        VinculoGoogle vinculo = new VinculoGoogle(custodia.nuevoIdentificador(), "temporal", reloj.instant(), reloj.instant().plusSeconds(600));
        vinculo.asignarUsuario(ana.getId());
        vinculo.concederPermisoEscritura();
        vinculo.renovarCredencial(custodia.cifrar(vinculo.getId() + ":token", "refresh"));
        vinculos.saveAndFlush(vinculo);
        when(google.renovar("refresh")).thenThrow(new GoogleCalendarException("Reconecta", true));
        autenticarAna();
        try {
            assertThatThrownBy(() -> agendaGoogle.crearRecordatorio("Origen", "Destino", LocalDateTime.now(reloj),
                    LocalDateTime.now(reloj).plusHours(1), 0)).isInstanceOf(GoogleCalendarException.class);
            assertThat(vinculos.findById(vinculo.getId()).orElseThrow().isReautorizar()).isTrue();
        } finally { SecurityContextHolder.clearContext(); }
    }
    @Test
    void duracionAutomaticaUsaRutaDisponibleYAdmiteAusenciaDeOpciones() throws Exception {
        var opcion = new com.miapp.movilidad.dto.RutaCombinada.Opcion(null, null, List.of(), 37, 1, 200, true, null);
        var resultado = new com.miapp.movilidad.dto.RutaCombinada(null, null, List.of(), "", false, false, true, List.of(), List.of(opcion));
        when(rutasAutomaticas.buscar(any())).thenReturn(resultado);
        mvc.perform(get("/rutas/duracion").with(comoAna()).param("origen", "Casa").param("destino", "Clase")
                .param("origenLat", "40.4").param("origenLon", "-3.7").param("destinoLat", "40.5").param("destinoLon", "-3.8"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.minutos").value(37));
        verify(rutasAutomaticas).buscar(argThat(f -> f.isSalirAhora() && f.getEnViaje() == null));
        when(rutasAutomaticas.buscar(any())).thenReturn(new com.miapp.movilidad.dto.RutaCombinada(null, null, List.of(), "", false, false, false, List.of(), List.of()));
        mvc.perform(get("/rutas/duracion").with(comoAna())).andExpect(status().isOk())
                .andExpect(jsonPath("$.disponible").value(false)).andExpect(jsonPath("$.minutos").doesNotExist());
    }

    @Test
    void guardaTrayectoSinDuracionYLoMuestraPendiente() throws Exception {
        mvc.perform(post("/trayectos/guardar").with(comoAna()).with(csrf())
                .param("nombre", "Sin duración").param("origenNombre", "Casa").param("destinoNombre", "Clase")
                .param("origenLat", "40.4").param("origenLon", "-3.7")
                .param("destinoLat", "40.5").param("destinoLon", "-3.8")
                .param("horaObjetivo", "09:00").param("minutosBase", ""))
                .andExpect(redirectedUrl("/hoy"));
        var guardado = trayectos.findByUsuarioIdOrderByNombreAsc(ana.getId()).stream()
                .filter(t -> t.getNombre().equals("Sin duración")).findFirst().orElseThrow();
        assertThat(guardado.getMinutosBase()).isZero();
        mvc.perform(get("/trayectos").with(comoAna())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Duración pendiente")));
        mvc.perform(get("/trayectos/" + guardado.getId() + "/plan").with(comoAna()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Duración pendiente")));
    }

    @Test
    void laboratorioAislaCuentasYExigeCsrf() throws Exception {
        mvc.perform(get("/hoy").with(comoAna())).andExpect(status().isOk());
        mvc.perform(post("/api/personal").with(comoAna()).contentType("application/json").content("{\"nota\":\"privada\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/personal").with(comoAna()).with(csrf()).contentType("application/json").content("{\"nota\":\"privada\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/personal").with(comoAna())).andExpect(jsonPath("$.nota").value("privada"));
        mvc.perform(get("/api/personal").with(oidcLogin().idToken(t -> t.subject(bruno.getGoogleSub()))))
                .andExpect(content().json("{}"));
        mvc.perform(post("/api/personal/eliminar").with(comoAna()).with(csrf()).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        assertThat(usuarios.findById(ana.getId())).isPresent();
    }

    @Test
    void portadaMuestraSoloCitasPropiasDeHoyYConservaBuscador() throws Exception {
        var hoy = LocalDateTime.now(reloj).withHour(12).withMinute(0);
        citas.save(new CitaMovilidad("Viaje de hoy de Ana", hoy, propio));
        citas.save(new CitaMovilidad("Viaje secreto de Bruno", hoy, ajeno));
        citas.save(new CitaMovilidad("Viaje futuro de Ana", hoy.plusDays(1), propio));
        mvc.perform(get("/").with(comoAna())).andExpect(redirectedUrl("/hoy"));
        mvc.perform(get("/hoy").with(comoAna())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Viaje de hoy de Ana")))
                .andExpect(content().string(not(containsString("Viaje secreto de Bruno"))))
                .andExpect(content().string(not(containsString("Viaje futuro de Ana"))))
                .andExpect(content().string(containsString("id=\"busqueda-ruta\"")))
                .andExpect(content().string(not(containsString("id=\"laboratorio\""))));
        mvc.perform(get("/laboratorio").with(comoAna())).andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"laboratorio\"")));
    }

    @Test
    void laboratorioExponeEstadoYBorraSoloCuentaActual() throws Exception {
        mvc.perform(get("/api/personal/sistema").with(comoAna()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].red").isString());
        mvc.perform(post("/api/personal").with(comoAna()).with(csrf()).contentType("application/json")
                .content("{\"ultimoEscenario\":{\"simulado\":true}}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/personal/proximo-viaje").with(comoAna()))
                .andExpect(jsonPath("$.simulado").value(true));
        mvc.perform(post("/api/personal/eliminar").with(comoAna()).with(csrf()).contentType("application/json")
                .content("{\"confirmacion\":\"ELIMINAR\"}"))
                .andExpect(status().isOk());
        assertThat(usuarios.findById(ana.getId())).isEmpty();
        assertThat(usuarios.findById(bruno.getId())).isPresent();
    }
}
