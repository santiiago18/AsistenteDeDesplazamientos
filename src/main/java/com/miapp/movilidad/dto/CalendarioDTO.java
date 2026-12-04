package com.miapp.movilidad.dto;

import java.time.LocalDate;
import java.util.List;

public record CalendarioDTO(LocalDate date, boolean global, List<String> counties) {
}
