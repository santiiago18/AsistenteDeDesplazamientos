package com.miapp.movilidad.controller;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import com.miapp.movilidad.dto.ConsultaPlanFormulario;
import com.miapp.movilidad.dto.PlanTrayecto;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.service.AvisoTrayectoService;
import com.miapp.movilidad.service.OperacionTrayectoException;
import com.miapp.movilidad.service.ViajeRealService;
import com.miapp.movilidad.service.impl.PlanificadorService;
import com.miapp.movilidad.service.impl.IncidenciasRenfeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PlanificadorController {
    private static final List<String> DIAS = List.of(
            "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo");

    private final PlanificadorService planificador;
    private final ViajeRealService viajes;
    private final AvisoTrayectoService avisos;
    private final Clock reloj;
    private final IncidenciasRenfeService incidencias;

    public PlanificadorController(PlanificadorService planificador, ViajeRealService viajes,
                                  AvisoTrayectoService avisos, Clock reloj, IncidenciasRenfeService incidencias) {
        this.planificador = planificador;
        this.viajes = viajes;
        this.avisos = avisos;
        this.reloj = reloj;
        this.incidencias = incidencias;
    }

    @GetMapping("/trayectos/{id}/plan")
    public String consultar(@PathVariable Long id, @ModelAttribute("consulta") ConsultaPlanFormulario formulario,
                            BindingResult errores, Model modelo) {
        LocalDateTime ahora;
        LocalDate hoy;
        LocalDate fecha;
        LocalDateTime momentoConsulta;
        int retraso;
        boolean simulacion;
        Long vencimiento;
        PlanTrayecto plan;
        Trayecto principal;

        ahora = LocalDateTime.now(reloj);
        hoy = ahora.toLocalDate();
        fecha = hoy;
        momentoConsulta = ahora;
        retraso = 0;
        validarConsulta(formulario, errores, hoy);
        simulacion = !errores.hasErrors() && (formulario.getHoraPrueba() != null
                || formulario.getRetrasoSimulado() != null && formulario.getRetrasoSimulado() > 0);
        if (!errores.hasErrors()) {
            if (formulario.getFecha() != null) {
                fecha = formulario.getFecha();
            }
            if (fecha.isAfter(hoy)) {
                momentoConsulta = fecha.atStartOfDay();
            }
            if (formulario.getHoraPrueba() != null) {
                momentoConsulta = fecha.atTime(formulario.getHoraPrueba());
            }
            if (formulario.getRetrasoSimulado() != null) {
                retraso = formulario.getRetrasoSimulado();
            }
            formulario.setFecha(fecha);
        }
        plan = planificador.planificar(id, fecha, momentoConsulta, retraso, simulacion);
        principal = plan.getOpciones().get(0).getTrayecto();
        modelo.addAttribute("plan", plan);
        modelo.addAttribute("principal", principal);
        modelo.addAttribute("simulacion", simulacion);
        modelo.addAttribute("hoy", hoy);
        modelo.addAttribute("limiteFecha", hoy.plusDays(14));
        vencimiento = null;
        if (!simulacion && fecha.equals(hoy) && plan.getRecomendada().isATiempo()) {
            vencimiento = plan.getRecomendada().getSalidaLimite().atZone(reloj.getZone()).toInstant().toEpochMilli();
        }
        modelo.addAttribute("vencimiento", vencimiento);
        modelo.addAttribute("zona", reloj.getZone());
        modelo.addAttribute("diasSemana", DIAS);
        modelo.addAttribute("diasProgramados", diasProgramados(principal));
        modelo.addAttribute("viajeEnCurso", viajes.consultarEnCurso(id).orElse(null));
        modelo.addAttribute("viajesReales", viajes.consultarHistorial(id));
        modelo.addAttribute("avisosRenfe", incidencias.paraLineas(principal.getTramos(), fecha));
        return "plan-trayecto";
    }

    @PostMapping("/trayectos/{id}/viajes/iniciar")
    public String iniciar(@PathVariable Long id, RedirectAttributes redireccion) {
        return operarViaje(id, () -> viajes.iniciar(id), "Viaje iniciado.", redireccion);
    }

    @PostMapping("/trayectos/{id}/viajes/finalizar")
    public String finalizar(@PathVariable Long id, RedirectAttributes redireccion) {
        return operarViaje(id, () -> viajes.finalizar(id), "Duración real guardada.", redireccion);
    }

    @PostMapping("/trayectos/{id}/viajes/cancelar")
    public String cancelar(@PathVariable Long id, RedirectAttributes redireccion) {
        return operarViaje(id, () -> viajes.cancelar(id), "Registro del viaje cancelado.", redireccion);
    }

    @PostMapping("/trayectos/{id}/avisos")
    public String configurarAvisos(@PathVariable Long id, @RequestParam(required = false) List<Integer> dias,
                                    @RequestParam(defaultValue = "10") int umbral, RedirectAttributes redireccion) {
        List<Integer> seleccion;

        seleccion = List.of();
        if (dias != null) {
            seleccion = dias;
        }
        try {
            avisos.configurar(id, seleccion, umbral);
            redireccion.addFlashAttribute("mensaje", "Preferencias de avisos guardadas.");
        } catch (OperacionTrayectoException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:/trayectos/" + id + "/plan#avisos";
    }

    @PostMapping("/avisos/{id}/leido")
    public String marcarLeido(@PathVariable Long id) {
        avisos.marcarLeido(id);
        return "redirect:/trayectos";
    }

    private String operarViaje(Long id, Runnable operacion, String mensaje, RedirectAttributes redireccion) {
        try {
            operacion.run();
            redireccion.addFlashAttribute("mensaje", mensaje);
        } catch (OperacionTrayectoException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:/trayectos/" + id + "/plan#viajes";
    }

    private List<Integer> diasProgramados(Trayecto trayecto) {
        List<Integer> dias;
        DayOfWeek dia;
        int valor;

        dias = new ArrayList<>();
        for (valor = 1; valor <= DIAS.size(); valor++) {
            dia = DayOfWeek.of(valor);
            if (avisos.estaProgramado(trayecto, dia)) {
                dias.add(valor);
            }
        }
        return dias;
    }

    private void validarConsulta(ConsultaPlanFormulario formulario, BindingResult errores, LocalDate hoy) {
        LocalDate fecha;
        Integer retraso;

        fecha = formulario.getFecha();
        retraso = formulario.getRetrasoSimulado();
        if (fecha != null && (fecha.isBefore(hoy) || fecha.isAfter(hoy.plusDays(14)))) {
            errores.rejectValue("fecha", "plan.fecha", "Elige un día entre hoy y los próximos 14 días.");
        }
        if (retraso != null && (retraso < 0 || retraso > 180)) {
            errores.rejectValue("retrasoSimulado", "plan.retraso", "El retraso debe estar entre 0 y 180 minutos.");
        }
    }
}
