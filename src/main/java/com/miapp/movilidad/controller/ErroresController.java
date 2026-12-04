package com.miapp.movilidad.controller;

import com.miapp.movilidad.service.RegistroNoEncontradoException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

@ControllerAdvice
public class ErroresController {
    @ExceptionHandler(RegistroNoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String mostrarNoEncontrado(RegistroNoEncontradoException excepcion, Model modelo) {
        modelo.addAttribute("detalle", excepcion.getMessage());
        return "error-operacion";
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String mostrarConflicto(Model modelo) {
        modelo.addAttribute("detalle", "Hay un dato duplicado o relacionado con otro registro. Revisa los cambios.");
        return "error-operacion";
    }
}
