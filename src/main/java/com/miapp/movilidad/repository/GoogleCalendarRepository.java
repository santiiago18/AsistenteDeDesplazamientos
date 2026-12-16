package com.miapp.movilidad.repository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;
import com.miapp.movilidad.dto.EventoGoogle;
import com.miapp.movilidad.service.GoogleCalendarException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Repository;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

@Repository
public class GoogleCalendarRepository {
    private static final String ALCANCE = "openid email https://www.googleapis.com/auth/calendar.events";
    private static final String API = "https://www.googleapis.com/calendar/v3/calendars/primary/events";
    private final RestClient cliente;
    private final Clock reloj;
    private final String id;
    private final String secreto;
    private final String retorno;

    public GoogleCalendarRepository(RestClient cliente, Clock reloj,
            @Value("${app.google-calendar.client-id}") String id,
            @Value("${app.google-calendar.client-secret}") String secreto,
            @Value("${app.google-calendar.redirect-uri}") String retorno) {
        this.cliente = cliente;
        this.reloj = reloj;
        this.id = id;
        this.secreto = secreto;
        this.retorno = retorno;
    }

    public boolean configurado() {
        return !id.isBlank() && !secreto.isBlank();
    }

    public String autorizar(String estado, String desafio) {
        return UriComponentsBuilder.fromUriString("https://accounts.google.com/o/oauth2/v2/auth")
                .queryParam("client_id", id).queryParam("redirect_uri", retorno).queryParam("response_type", "code")
                .queryParam("scope", ALCANCE).queryParam("access_type", "offline").queryParam("prompt", "consent")
                .queryParam("state", estado).queryParam("code_challenge", desafio)
                .queryParam("code_challenge_method", "S256").build().encode().toUriString();
    }

    public Tokens intercambiar(String codigo, String verificador) {
        MultiValueMap<String, String> parametros;

        parametros = parametrosToken("authorization_code");
        parametros.add("code", codigo);
        parametros.add("code_verifier", verificador);
        parametros.add("redirect_uri", retorno);
        return solicitarToken(parametros);
    }

    public String identidad(String acceso) {
        try {
            JsonNode identidad = cliente.get().uri("https://openidconnect.googleapis.com/v1/userinfo")
                    .headers(cabeceras -> cabeceras.setBearerAuth(acceso)).retrieve().body(JsonNode.class);
            if (identidad != null && !identidad.path("sub").asText().isBlank()) return identidad.path("sub").asText();
        } catch (RestClientException excepcion) {
            throw new GoogleCalendarException("No se pudo verificar la cuenta de Google Calendar.", false);
        }
        throw new GoogleCalendarException("Google no devolvió la identidad de la cuenta.", false);
    }

    public Tokens renovar(String refresh) {
        MultiValueMap<String, String> parametros;

        parametros = parametrosToken("refresh_token");
        parametros.add("refresh_token", refresh);
        return solicitarToken(parametros);
    }

    public List<EventoGoogle> consultar(String acceso, Instant desde, Instant hasta) {
        List<EventoGoogle> eventos;
        String pagina;
        JsonNode resultado;
        int intento;

        eventos = new ArrayList<>();
        pagina = "";
        try {
            for (intento = 0; intento < 10; intento++) {
                resultado = consultarPagina(acceso, desde, hasta, pagina);
                for (JsonNode evento : resultado.path("items")) {
                    agregar(eventos, evento, desde, hasta);
                }
                pagina = resultado.path("nextPageToken").asText();
                if (pagina.isBlank()) {
                    return List.copyOf(eventos);
                }
            }
        } catch (RestClientResponseException excepcion) {
            throw new GoogleCalendarException("Google Calendar no pudo devolver los próximos eventos.",
                    excepcion.getStatusCode().value() == 401);
        } catch (RestClientException excepcion) {
            throw new GoogleCalendarException("Google Calendar no está disponible en este momento.", false);
        }
        throw new GoogleCalendarException("El calendario supera el límite de eventos de la consulta.", false);
    }

    public void crearRecordatorio(String acceso, String titulo, String descripcion, String ubicacion,
                                  String inicio, String fin, String zona) {
        Map<String, Object> cuerpo = Map.of(
                "summary", titulo,
                "description", descripcion,
                "location", ubicacion,
                "start", Map.of("dateTime", inicio, "timeZone", zona),
                "end", Map.of("dateTime", fin, "timeZone", zona),
                "reminders", Map.of("useDefault", false,
                        "overrides", List.of(Map.of("method", "popup", "minutes", 10))));
        try {
            cliente.post().uri(API).headers(cabeceras -> cabeceras.setBearerAuth(acceso))
                    .contentType(MediaType.APPLICATION_JSON).body(cuerpo).retrieve().toBodilessEntity();
        } catch (RestClientResponseException excepcion) {
            String cuerpoError = excepcion.getResponseBodyAsString();
            String cuerpoNormalizado = cuerpoError.toLowerCase(Locale.ROOT);
            boolean permisosInsuficientes = excepcion.getStatusCode().value() == 403
                    && (cuerpoNormalizado.contains("insufficient") || cuerpoNormalizado.contains("scope"));
            throw new GoogleCalendarException(permisosInsuficientes
                    ? "Vuelve a autorizar Google Calendar para permitir crear recordatorios."
                    : "Google Calendar no pudo guardar el recordatorio.",
                    excepcion.getStatusCode().value() == 401 || permisosInsuficientes);
        } catch (RestClientException excepcion) {
            throw new GoogleCalendarException("No se pudo contactar con Google Calendar.", false);
        }
    }

    private JsonNode consultarPagina(String acceso, Instant desde, Instant hasta, String pagina) {
        UriComponentsBuilder uri;
        JsonNode cuerpo;

        uri = UriComponentsBuilder.fromUriString(API).queryParam("singleEvents", true)
                .queryParam("orderBy", "startTime").queryParam("showDeleted", false)
                .queryParam("maxResults", 250).queryParam("timeMin", desde.toString())
                .queryParam("timeMax", hasta.toString())
                .queryParam("fields", "nextPageToken,items(id,summary,location,start(dateTime,date),status)");
        if (!pagina.isBlank()) {
            uri.queryParam("pageToken", pagina);
        }
        cuerpo = cliente.get().uri(uri.build().encode().toUri()).headers(cabeceras -> cabeceras.setBearerAuth(acceso))
                .retrieve().body(JsonNode.class);
        if (cuerpo == null || !cuerpo.isObject()) {
            throw new GoogleCalendarException("Google devolvió un calendario ilegible.", false);
        }
        return cuerpo;
    }

    private void agregar(List<EventoGoogle> eventos, JsonNode evento, Instant desde, Instant hasta) {
        String inicio;
        String fecha;
        Instant instante;

        inicio = evento.path("start").path("dateTime").asText();
        fecha = evento.path("start").path("date").asText();
        if (!"cancelled".equals(evento.path("status").asText())) {
            try {
                if (!inicio.isBlank()) {
                    instante = OffsetDateTime.parse(inicio).toInstant();
                } else if (!fecha.isBlank()) {
                    instante = LocalDate.parse(fecha).atStartOfDay(reloj.getZone()).toInstant();
                } else {
                    instante = null;
                }
                if (instante != null && !instante.isBefore(desde) && instante.isBefore(hasta)) {
                    eventos.add(new EventoGoogle(evento.path("id").asText(), evento.path("summary").asText("Evento"),
                            evento.path("location").asText(), instante.atZone(reloj.getZone()).toLocalDateTime()));
                }
            } catch (DateTimeParseException excepcion) {
                // Un evento con fecha ilegible se omite de la planificación.
            }
        }
    }

    private MultiValueMap<String, String> parametrosToken(String tipo) {
        MultiValueMap<String, String> parametros;

        parametros = new LinkedMultiValueMap<>();
        parametros.add("client_id", id);
        parametros.add("client_secret", secreto);
        parametros.add("grant_type", tipo);
        return parametros;
    }

    private Tokens solicitarToken(MultiValueMap<String, String> parametros) {
        JsonNode cuerpo;

        try {
            cuerpo = cliente.post().uri("https://oauth2.googleapis.com/token").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(parametros).retrieve().body(JsonNode.class);
            if (cuerpo != null && !cuerpo.path("access_token").asText().isBlank()) {
                return new Tokens(cuerpo.path("access_token").asText(), cuerpo.path("refresh_token").asText());
            }
        } catch (RestClientResponseException excepcion) {
            if (excepcion.getStatusCode().is4xxClientError() && excepcion.getResponseBodyAsString().contains("invalid_grant")) {
                throw new GoogleCalendarException("Google requiere volver a autorizar el calendario.", true);
            }
            throw new GoogleCalendarException("Comprueba las credenciales de Google Calendar.", false);
        } catch (RestClientException excepcion) {
            throw new GoogleCalendarException("No se pudo contactar con Google Calendar.", false);
        }
        throw new GoogleCalendarException("La respuesta de autorización de Google está incompleta.", false);
    }

    public record Tokens(String acceso, String refresh) {
    }
}
