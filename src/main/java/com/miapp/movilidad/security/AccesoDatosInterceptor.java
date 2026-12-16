package com.miapp.movilidad.security;

import java.util.Map;
import com.miapp.movilidad.controller.AgendaController;
import com.miapp.movilidad.controller.MonitoreoController;
import com.miapp.movilidad.controller.PlanificadorController;
import com.miapp.movilidad.controller.RutasCombinadasController;
import com.miapp.movilidad.controller.TrayectoController;
import com.miapp.movilidad.repository.AvisoTrayectoRepository;
import com.miapp.movilidad.repository.CitaMovilidadRepository;
import com.miapp.movilidad.repository.TrayectoRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.server.ResponseStatusException;

/** Frontera HTTP: las tareas programadas conservan acceso interno sin depender de una sesión. */
@Component
public class AccesoDatosInterceptor implements HandlerInterceptor {
    private final UsuarioActual actual;
    private final TrayectoRepository trayectos;
    private final CitaMovilidadRepository citas;
    private final AvisoTrayectoRepository avisos;

    public AccesoDatosInterceptor(UsuarioActual actual, TrayectoRepository trayectos,
                                 CitaMovilidadRepository citas, AvisoTrayectoRepository avisos) {
        this.actual = actual;
        this.trayectos = trayectos;
        this.citas = citas;
        this.avisos = avisos;
    }

    @Override
    public boolean preHandle(HttpServletRequest peticion, HttpServletResponse respuesta, Object handler) {
        if (!(handler instanceof HandlerMethod metodo)) return true;
        Class<?> tipo = metodo.getBeanType();
        if (tipo != TrayectoController.class && tipo != MonitoreoController.class
                && tipo != PlanificadorController.class && tipo != AgendaController.class
                && tipo != RutasCombinadasController.class) return true;
        Long usuarioId = actual.id();
        @SuppressWarnings("unchecked")
        Map<String, String> variables = (Map<String, String>) peticion.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        Long id = numero(variables == null ? null : variables.get("id"));
        if (id != null) {
            boolean propio;
            if (tipo == AgendaController.class) propio = citas.existsByIdAndTrayectoUsuarioId(id, usuarioId);
            else if (tipo == PlanificadorController.class && metodo.getMethod().getName().equals("marcarLeido")) {
                propio = avisos.existsByIdAndTrayectoUsuarioId(id, usuarioId);
            } else propio = trayectos.existsByIdAndUsuarioId(id, usuarioId);
            comprobar(propio);
        }
        if (tipo == TrayectoController.class) {
            comprobarTrayecto(peticion, "id", usuarioId);
            comprobarTrayecto(peticion, "alternativaDe", usuarioId);
        }
        if (tipo == AgendaController.class || tipo == RutasCombinadasController.class) {
            comprobarTrayecto(peticion, "trayecto", usuarioId);
            comprobarTrayecto(peticion, "trayectoId", usuarioId);
        }
        return true;
    }

    private void comprobarTrayecto(HttpServletRequest peticion, String campo, Long usuarioId) {
        String[] valores = peticion.getParameterValues(campo);
        if (valores == null) return;
        // Comprueba todos los valores para evitar discrepancias con el binding de parámetros repetidos.
        for (String valor : valores) {
            Long id = numero(valor);
            if (id != null) comprobar(trayectos.existsByIdAndUsuarioId(id, usuarioId));
        }
    }

    private Long numero(String valor) {
        if (valor == null || valor.isBlank()) return null;
        try { return Long.valueOf(valor); }
        catch (NumberFormatException excepcion) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST); }
    }

    private void comprobar(boolean permitido) {
        if (!permitido) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El registro no está disponible.");
    }
}
