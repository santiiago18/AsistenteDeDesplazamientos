package com.miapp.movilidad.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.miapp.movilidad.model.VinculoTelegramPendiente;
import com.miapp.movilidad.repository.UsuarioTelegramRepository;
import com.miapp.movilidad.repository.VinculoTelegramPendienteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.Map;

@Service
public class TelegramBotService {
 private static final Logger LOG=LoggerFactory.getLogger(TelegramBotService.class);
 private final String token; private final ObjectMapper json; private final VinculoTelegramPendienteRepository pendientes; private final UsuarioTelegramRepository usuarios;
 private long offset;
 public TelegramBotService(@Value("${app.telegram.bot-token:}") String token,ObjectMapper json,VinculoTelegramPendienteRepository pendientes,UsuarioTelegramRepository usuarios){this.token=token;this.json=json;this.pendientes=pendientes;this.usuarios=usuarios;}
 public boolean configurado(){return !token.isBlank();}
 public String crearCodigo(com.miapp.movilidad.model.Usuario usuario){String c=java.util.UUID.randomUUID().toString().replace("-", "").substring(0,8).toUpperCase();pendientes.save(new VinculoTelegramPendiente(c,usuario,java.time.LocalDateTime.now().plusMinutes(10)));return c;}
 public void iniciarSondeo(){sondear();}
 private String endpoint(String metodo){return "https://api.telegram.org/bot"+token.trim()+"/"+metodo;}
 public void enviar(Long chat,String mensaje){if(!configurado())return; try{RestClient.create().post().uri(endpoint("sendMessage")).contentType(MediaType.APPLICATION_JSON).body(Map.of("chat_id",chat,"text",mensaje)).retrieve().toBodilessEntity();}catch(Exception e){LOG.warn("No se pudo enviar aviso a Telegram.",e);}}
 @org.springframework.transaction.annotation.Transactional
 public void sondear(){if(!configurado())return;try{String body=RestClient.create().get().uri(endpoint("getUpdates")+"?offset="+offset+"&timeout=0").retrieve().body(String.class);JsonNode root=json.readTree(body);for(JsonNode u:root.path("result")){offset=Math.max(offset,u.path("update_id").asLong()+1);JsonNode m=u.path("message");if(!m.isMissingNode())procesar(m.path("chat").path("id").asLong(),m.path("text").asText(""));}}catch(Exception e){LOG.warn("No se pudieron consultar actualizaciones de Telegram. Verifica TELEGRAM_BOT_TOKEN en la configuración de ejecución.",e);}}
 private void procesar(long chat,String texto){if(texto.startsWith("/start")||texto.startsWith("/ayuda")){enviar(chat,"Para vincular tu cuenta, envía /vincular CODIGO desde Mi cuenta en la aplicación. Para desconectar, envía /desvincular.");return;}if(texto.startsWith("/desvincular")){usuarios.findByTelegramChatId(chat).ifPresent(u->{u.vincularTelegram(null);usuarios.save(u);});enviar(chat,"Telegram se ha desvinculado de tu cuenta.");return;}if(texto.startsWith("/vincular ")){String code=texto.substring(10).trim();pendientes.findByCodigoAndCaducaAfter(code,java.time.LocalDateTime.now()).ifPresentOrElse(p->{p.getUsuario().vincularTelegram(chat);usuarios.save(p.getUsuario());pendientes.delete(p);enviar(chat,"Cuenta vinculada. Recibirás recordatorios de tu agenda 24 horas y 1 hora antes.");},()->enviar(chat,"Código inválido o caducado. Genera uno nuevo desde Mi cuenta."));}}
}
