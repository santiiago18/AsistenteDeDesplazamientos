package com.miapp.movilidad.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.miapp.movilidad.dto.EventoGoogle;
import com.miapp.movilidad.dto.UbicacionTransporte;
import com.miapp.movilidad.model.VinculoGoogle;
import com.miapp.movilidad.repository.GoogleCalendarRepository;
import com.miapp.movilidad.repository.VinculoGoogleRepository;
import com.miapp.movilidad.service.GoogleCalendarException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgendaGoogleService {
    public static final Duration DURACION_VINCULO = Duration.ofDays(90);
    private static final Duration INTERVALO = Duration.ofMinutes(15);
    private static final Duration HORIZONTE = Duration.ofDays(14);
    private final GoogleCalendarRepository google;
    private final VinculoGoogleRepository vinculos;
    private final CustodiaGoogle custodia;
    private final ObjectMapper json;
    private final Clock reloj;
    private final com.miapp.movilidad.security.UsuarioActual actual;

    public AgendaGoogleService(GoogleCalendarRepository google, VinculoGoogleRepository vinculos,
                               CustodiaGoogle custodia, ObjectMapper json, Clock reloj, com.miapp.movilidad.security.UsuarioActual actual) {
        this.actual = actual;
        this.google = google;
        this.vinculos = vinculos;
        this.custodia = custodia;
        this.json = json;
        this.reloj = reloj;
    }

    public boolean configurado() {
        return google.configurado();
    }

    public String enlaceGoogle(String estado, String pkce) {
        comprobarConfiguracion();
        return google.autorizar(estado, custodia.huella(pkce));
    }

    @Transactional
    public synchronized void conectar(String codigo, String pkce) {
        GoogleCalendarRepository.Tokens tokens;
        VinculoGoogle vinculo;
        VinculoGoogle previo;
        String id;
        Instant ahora;

        comprobarConfiguracion();
        var usuario = actual.obtener();
        tokens = google.intercambiar(codigo, pkce);
        if (!custodia.coincide(usuario.getGoogleSub(), google.identidad(tokens.acceso()))) {
            throw new GoogleCalendarException("Conecta Calendar con la misma cuenta de Google con la que has iniciado sesión.", false);
        }
        if (tokens.refresh().isBlank()) {
            throw new GoogleCalendarException("Google no concedió acceso para sincronizar en segundo plano.", true);
        }
        ahora = reloj.instant();
        id = custodia.nuevoIdentificador();
        vinculo = new VinculoGoogle(id, custodia.cifrar(id + ":token", tokens.refresh()), ahora,
                ahora.plus(DURACION_VINCULO));
        vinculo.asignarUsuario(usuario.getId());
        vinculo.concederPermisoEscritura();
        previo = vinculos.findByUsuarioId(usuario.getId()).orElse(null);
        if (previo != null) {
            copiarOrigen(previo, vinculo);
            vinculos.delete(previo);
            vinculos.flush();
        }
        actualizar(vinculo, tokens, ahora);
        vinculos.save(vinculo);
    }

    @Transactional(readOnly = true)
    public Vista consultar() {
        VinculoGoogle vinculo;
        LocalDateTime ultimo;

        vinculo = buscarVinculo();
        if (vinculo == null || !configurado()) {
            return new Vista(false, false, null, null, List.of(), null);
        }
        ultimo = vinculo.getSincronizada() == null ? null
                : LocalDateTime.ofInstant(vinculo.getSincronizada(), reloj.getZone());
        try {
            boolean reautorizar = vinculo.isReautorizar() || !vinculo.tienePermisoEscritura();
            String aviso = !vinculo.tienePermisoEscritura()
                    ? "Vuelve a autorizar Google Calendar para permitir crear recordatorios."
                    : vinculo.getAviso();
            return new Vista(true, reautorizar, aviso, ultimo,
                    leerEventos(vinculo), leerOrigen(vinculo));
        } catch (IllegalArgumentException | IllegalStateException excepcion) {
            return new Vista(true, true, "Vuelve a autorizar Google Calendar.", ultimo, List.of(), null);
        }
    }

    @Transactional
    public synchronized void definirOrigen(UbicacionTransporte ubicacion) {
        VinculoGoogle vinculo;

        vinculo = buscarVinculo();
        if (vinculo == null) {
            throw new GoogleCalendarException("Conecta Google Calendar para guardar el origen habitual.", true);
        }
        vinculo.guardarOrigen(cifrar(vinculo.getId() + ":origen", ubicacion));
    }

    @Transactional(noRollbackFor = GoogleCalendarException.class)
    public synchronized void crearRecordatorio(String origen, String destino,
                                                LocalDateTime salida, LocalDateTime llegada,
                                                int transbordos) {
        VinculoGoogle vinculo = buscarVinculo();
        Instant ahora = reloj.instant();
        if (vinculo == null) {
            throw new GoogleCalendarException("Conecta Google Calendar para guardar el recordatorio.", true);
        }
        if (!vinculo.tienePermisoEscritura()) {
            vinculo.registrarFallo("Vuelve a autorizar Google Calendar para permitir crear recordatorios.", true,
                    ahora.plus(INTERVALO));
            throw new GoogleCalendarException("Vuelve a autorizar Google Calendar para permitir crear recordatorios.", true);
        }
        try {
            String refresh = custodia.descifrar(vinculo.getId() + ":token", vinculo.getCredencial());
            GoogleCalendarRepository.Tokens tokens = google.renovar(refresh);
            if (!tokens.refresh().isBlank()) {
                vinculo.renovarCredencial(custodia.cifrar(vinculo.getId() + ":token", tokens.refresh()));
            }
            String titulo = "Desplazamiento: " + origen + " → " + destino;
            String descripcion = "Salida prevista: " + salida.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    + "\nLlegada prevista: " + llegada.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    + "\nDuración aproximada: " + Duration.between(salida, llegada).toMinutes() + " min"
                    + "\nTransbordos: " + transbordos;
            google.crearRecordatorio(tokens.acceso(), titulo, descripcion, origen,
                    salida.atZone(reloj.getZone()).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    llegada.atZone(reloj.getZone()).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    reloj.getZone().getId());
            actualizar(vinculo, tokens, ahora);
        } catch (GoogleCalendarException excepcion) {
            vinculo.registrarFallo(excepcion.getMessage(), excepcion.requiereReconectar(), ahora.plus(INTERVALO));
            throw excepcion;
        } catch (IllegalArgumentException | IllegalStateException excepcion) {
            vinculo.registrarFallo("Vuelve a autorizar Google Calendar.", true, ahora.plus(INTERVALO));
            throw new GoogleCalendarException("Vuelve a autorizar Google Calendar.", true);
        }
    }

    @Transactional
    public synchronized void desconectar() {
        VinculoGoogle vinculo;

        vinculo = buscarVinculo();
        if (vinculo != null) {
            vinculos.delete(vinculo);
        }
    }

    @Scheduled(initialDelayString = "PT30S", fixedDelayString = "PT1M")
    @Transactional
    public synchronized void sincronizarCalendarios() {
        Instant ahora;

        if (configurado()) {
            ahora = reloj.instant();
            vinculos.deleteByVenceLessThanEqual(ahora);
            for (VinculoGoogle vinculo : vinculos.findTop5ByUsuarioIdIsNotNullAndReautorizarFalseAndProximaLessThanEqualAndVenceAfterOrderByProximaAsc(ahora, ahora)) {
                renovar(vinculo);
            }
        }
    }

    private void renovar(VinculoGoogle vinculo) {
        Instant ahora;
        GoogleCalendarRepository.Tokens tokens;
        String refresh;

        ahora = reloj.instant();
        try {
            refresh = custodia.descifrar(vinculo.getId() + ":token", vinculo.getCredencial());
            tokens = google.renovar(refresh);
            if (!tokens.refresh().isBlank()) {
                vinculo.renovarCredencial(custodia.cifrar(vinculo.getId() + ":token", tokens.refresh()));
            }
            actualizar(vinculo, tokens, ahora);
        } catch (GoogleCalendarException excepcion) {
            vinculo.registrarFallo(excepcion.getMessage(), excepcion.requiereReconectar(), ahora.plus(INTERVALO));
        } catch (IllegalArgumentException | IllegalStateException excepcion) {
            vinculo.registrarFallo("Vuelve a autorizar Google Calendar.", true, ahora.plus(INTERVALO));
        }
    }

    private void actualizar(VinculoGoogle vinculo, GoogleCalendarRepository.Tokens tokens, Instant ahora) {
        List<EventoGoogle> eventos;

        try {
            eventos = google.consultar(tokens.acceso(), ahora, ahora.plus(HORIZONTE));
            vinculo.sincronizar(cifrar(vinculo.getId() + ":agenda", eventos), ahora, ahora.plus(INTERVALO));
        } catch (GoogleCalendarException excepcion) {
            vinculo.registrarFallo(excepcion.getMessage(), excepcion.requiereReconectar(), ahora.plus(INTERVALO));
        }
    }

    private VinculoGoogle buscarVinculo() {
        return vinculos.findByUsuarioId(actual.id())
                .filter(vinculo -> vinculo.getVence().isAfter(reloj.instant())).orElse(null);
    }

    private void comprobarConfiguracion() {
        if (!configurado()) {
            throw new GoogleCalendarException("Falta configurar las credenciales de Google Calendar.", false);
        }
    }

    private void copiarOrigen(VinculoGoogle previo, VinculoGoogle nuevo) {
        if (previo.getOrigen() != null) {
            try {
                nuevo.guardarOrigen(cifrar(nuevo.getId() + ":origen", leerOrigen(previo)));
            } catch (IllegalStateException | IllegalArgumentException excepcion) {
                // Una rotación de credenciales requiere volver a elegir el origen.
            }
        }
    }

    private String cifrar(String contexto, Object dato) {
        try {
            return custodia.cifrar(contexto, json.writeValueAsString(dato));
        } catch (JsonProcessingException excepcion) {
            throw new IllegalStateException("No se pudo guardar la agenda.", excepcion);
        }
    }

    private List<EventoGoogle> leerEventos(VinculoGoogle vinculo) {
        LocalDateTime ahora;

        if (vinculo.getAgenda() == null) {
            return List.of();
        }
        ahora = LocalDateTime.now(reloj);
        try {
            return json.readValue(custodia.descifrar(vinculo.getId() + ":agenda", vinculo.getAgenda()),
                    new TypeReference<List<EventoGoogle>>() { }).stream().filter(evento -> !evento.inicio().isBefore(ahora)).toList();
        } catch (JsonProcessingException excepcion) {
            throw new IllegalStateException("No se pudo leer la agenda.", excepcion);
        }
    }

    private UbicacionTransporte leerOrigen(VinculoGoogle vinculo) {
        try {
            return vinculo.getOrigen() == null ? null : json.readValue(
                    custodia.descifrar(vinculo.getId() + ":origen", vinculo.getOrigen()), UbicacionTransporte.class);
        } catch (JsonProcessingException excepcion) {
            throw new IllegalStateException("No se pudo leer el origen guardado.", excepcion);
        }
    }

    public record Vista(boolean conectado, boolean reautorizar, String aviso, LocalDateTime sincronizada,
                        List<EventoGoogle> eventos, UbicacionTransporte origen) {
    }
}
