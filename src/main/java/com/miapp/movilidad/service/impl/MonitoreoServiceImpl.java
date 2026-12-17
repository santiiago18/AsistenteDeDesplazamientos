package com.miapp.movilidad.service.impl;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.miapp.movilidad.dto.ClimaDTO;
import com.miapp.movilidad.dto.EstadoTrayecto;
import com.miapp.movilidad.dto.TraficoDTO;
import com.miapp.movilidad.model.EjecucionMonitoreo;
import com.miapp.movilidad.model.TramoTrayecto;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.repository.EjecucionMonitoreoRepository;
import com.miapp.movilidad.service.CalendarioService;
import com.miapp.movilidad.service.ClimaService;
import com.miapp.movilidad.service.MonitoreoService;
import com.miapp.movilidad.service.TraficoService;
import com.miapp.movilidad.service.TrayectoService;
import org.springframework.stereotype.Service;

@Service
public class MonitoreoServiceImpl implements MonitoreoService {
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale ESPANOL = Locale.forLanguageTag("es-ES");
    private final EjecucionMonitoreoRepository ejecuciones;
    private final TrayectoService trayectos;
    private final CalendarioService calendario;
    private final ClimaService clima;
    private final TraficoService trafico;
    private final Clock reloj;

    public MonitoreoServiceImpl(EjecucionMonitoreoRepository ejecuciones, TrayectoService trayectos,
                               CalendarioService calendario, ClimaService clima, TraficoService trafico,
                               Clock reloj) {
        this.ejecuciones = ejecuciones;
        this.trayectos = trayectos;
        this.calendario = calendario;
        this.clima = clima;
        this.trafico = trafico;
        this.reloj = reloj;
    }

    @Override
    public List<EstadoTrayecto> listarEstados(Long usuarioId) {
        List<EstadoTrayecto> estados;
        Map<Long, EjecucionMonitoreo> ultimas;
        List<EjecucionMonitoreo> recientes;
        List<Trayecto> registrados;
        EjecucionMonitoreo ejecucion;
        Trayecto trayecto;
        int indice;

        estados = new ArrayList<>();
        ultimas = new HashMap<>();
        recientes = ejecuciones.buscarUltimasEjecuciones(usuarioId);
        registrados = trayectos.listar(usuarioId);
        for (indice = 0; indice < recientes.size(); indice++) {
            ejecucion = recientes.get(indice);
            ultimas.put(ejecucion.getTrayecto().getId(), ejecucion);
        }
        for (indice = 0; indice < registrados.size(); indice++) {
            trayecto = registrados.get(indice);
            estados.add(new EstadoTrayecto(trayecto, ultimas.get(trayecto.getId())));
        }
        return estados;
    }

    @Override
    public void analizar(Long trayectoId) {
        Trayecto trayecto;
        LocalDateTime fechaHora;
        Boolean diaNoLectivo;
        EjecucionMonitoreo ejecucion;

        trayecto = trayectos.obtener(trayectoId);
        fechaHora = LocalDateTime.now(reloj);
        diaNoLectivo = calendario.consultar(fechaHora.toLocalDate());
        if (Boolean.TRUE.equals(diaNoLectivo)) {
            ejecucion = new EjecucionMonitoreo(fechaHora, null, null, null, null, true, false,
                    "Hoy es día no lectivo o festivo. No es necesario salir a la hora habitual.", trayecto);
        } else {
            ejecucion = analizarDiaLaborable(trayecto, fechaHora, diaNoLectivo);
        }
        ejecuciones.save(ejecucion);
    }

    @Override
    public List<EjecucionMonitoreo> consultarHistorial(Long trayectoId) {
        return ejecuciones.findByTrayectoIdOrderByFechaHoraDescIdDesc(trayectoId);
    }

    private EjecucionMonitoreo analizarDiaLaborable(Trayecto trayecto, LocalDateTime fechaHora, Boolean diaNoLectivo) {
        TraficoDTO.Resumen resumen;
        ClimaDTO.Actual tiempo;
        Integer duracion;
        Integer retraso;
        Double temperatura;
        Double lluvia;
        int minutos;
        LocalDateTime salida;
        boolean alerta;
        String recomendacion;

        if (trayecto.getMinutosBase() <= 0) {
            return new EjecucionMonitoreo(fechaHora, null, null, null, null, diaNoLectivo, false,
                    "Duración pendiente. Busca una ruta o indica los minutos para calcular la hora de salida.", trayecto);
        }
        resumen = trafico.consultar(trayecto);
        tiempo = clima.consultar(trayecto.getDestinoLat(), trayecto.getDestinoLon());
        duracion = null;
        retraso = null;
        temperatura = null;
        lluvia = null;
        if (resumen != null) {
            duracion = convertirAMinutos(resumen.getTravelTimeInSeconds());
            retraso = convertirAMinutos(resumen.getTrafficDelayInSeconds());
        }
        if (tiempo != null) {
            temperatura = tiempo.getTemperatura();
            lluvia = tiempo.getPrecipitation();
        }
        minutos = calcularDuracion(trayecto, retraso, lluvia);
        salida = fechaHora.toLocalDate().atTime(trayecto.getHoraObjetivo()).minusMinutes(minutos);
        alerta = (retraso != null && retraso >= 10) || (lluvia != null && lluvia > 1.0);
        recomendacion = redactarRecomendacion(salida, fechaHora, retraso, lluvia, diaNoLectivo, alerta);
        return new EjecucionMonitoreo(fechaHora, duracion, retraso, temperatura, lluvia,
                diaNoLectivo, alerta, recomendacion, trayecto);
    }

    private Integer convertirAMinutos(Integer segundos) {
        Integer minutos;

        minutos = null;
        if (segundos != null && segundos >= 0) {
            minutos = (int) Math.ceil(segundos / 60.0);
        }
        return minutos;
    }

    private int calcularDuracion(Trayecto trayecto, Integer retraso, Double lluvia) {
        int minutos;
        int indice;
        List<TramoTrayecto> tramos;

        minutos = trayecto.getMinutosBase();
        tramos = trayecto.getTramos();
        if (retraso != null) {
            minutos += retraso;
        }
        if (lluvia != null && lluvia > 0.5) {
            minutos += 5;
        }
        for (indice = 0; indice < tramos.size(); indice++) {
            minutos += tramos.get(indice).getMinutosTransbordo();
        }
        return minutos;
    }

    private String redactarRecomendacion(LocalDateTime salida, LocalDateTime fechaHora, Integer retraso,
                                         Double lluvia, Boolean diaNoLectivo, boolean alerta) {
        StringBuilder mensaje;

        mensaje = new StringBuilder();
        if (alerta) {
            mensaje.append("¡Atención! ");
            if (retraso != null) {
                mensaje.append("Retraso estimado de ").append(retraso).append(" min. ");
            }
            if (lluvia != null) {
                mensaje.append(String.format(ESPANOL, "Precipitación de %.1f mm. ", lluvia));
            }
        }
        mensaje.append("Hora recomendada de salida: ").append(salida.format(HORA));
        if (salida.toLocalDate().isBefore(fechaHora.toLocalDate())) {
            mensaje.append(" (").append(salida.toLocalDate().format(FECHA)).append(")");
        }
        mensaje.append(".");
        if (alerta) {
            mensaje.append(" Valora una ruta alternativa.");
        }
        if (retraso == null) {
            mensaje.append(" Tráfico sin datos.");
        }
        if (lluvia == null) {
            mensaje.append(" Clima sin datos.");
        }
        if (diaNoLectivo == null) {
            mensaje.append(" Festivos sin verificar.");
        }
        return mensaje.toString();
    }
}
