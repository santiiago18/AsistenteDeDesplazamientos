package com.miapp.movilidad.dto;

import java.time.LocalDateTime;

public record EventoGoogle(String id, String titulo, String lugar, LocalDateTime inicio) {
}
