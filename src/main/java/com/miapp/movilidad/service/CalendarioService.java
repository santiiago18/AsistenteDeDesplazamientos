package com.miapp.movilidad.service;

import java.time.LocalDate;

public interface CalendarioService {
    Boolean consultar(LocalDate fecha);
}
