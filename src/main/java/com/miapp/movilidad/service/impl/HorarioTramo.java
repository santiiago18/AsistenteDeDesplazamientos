package com.miapp.movilidad.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import com.miapp.movilidad.service.DatoIncorrectoException;

final class HorarioTramo {
    private HorarioTramo() {
    }

    static String normalizar(String texto) {
        String normalizado;
        String[] valores;
        Set<String> horas;
        String hora;
        int indice;

        normalizado = null;
        if (texto != null && !texto.isBlank()) {
            if (texto.length() > 240) {
                throw new DatoIncorrectoException("salidas", "Introduce hasta 40 horas de salida.");
            }
            valores = texto.split(",", -1);
            horas = new TreeSet<>();
            for (indice = 0; indice < valores.length; indice++) {
                hora = valores[indice].strip();
                if (!hora.matches("([01][0-9]|2[0-3]):[0-5][0-9]")) {
                    throw new DatoIncorrectoException("salidas", "Escribe las salidas como 07:10, 07:30, 07:50.");
                }
                horas.add(hora);
            }
            normalizado = String.join(",", horas);
        }
        return normalizado;
    }

    static List<LocalTime> interpretar(String salidas) {
        List<LocalTime> horas;
        String[] valores;
        int indice;

        horas = new ArrayList<>();
        if (salidas != null && !salidas.isBlank()) {
            valores = salidas.split(",");
            for (indice = 0; indice < valores.length; indice++) {
                horas.add(LocalTime.parse(valores[indice]));
            }
        }
        return horas;
    }

    static LocalDateTime siguiente(List<LocalTime> horas, LocalDateTime desde, LocalDate ultimoDia) {
        LocalDateTime elegida;
        LocalDateTime candidata;
        int indice;

        elegida = desde;
        if (!horas.isEmpty()) {
            elegida = null;
            for (indice = 0; indice < horas.size() && elegida == null; indice++) {
                candidata = desde.toLocalDate().atTime(horas.get(indice));
                if (!candidata.isBefore(desde) && !candidata.toLocalDate().isAfter(ultimoDia)) {
                    elegida = candidata;
                }
            }
            if (elegida == null && desde.toLocalDate().isBefore(ultimoDia)) {
                elegida = desde.toLocalDate().plusDays(1).atTime(horas.get(0));
            }
        }
        return elegida;
    }

    static LocalDateTime anterior(List<LocalTime> horas, LocalDateTime hasta) {
        LocalDateTime elegida;
        LocalDateTime candidata;
        int indice;

        elegida = hasta;
        if (!horas.isEmpty()) {
            elegida = null;
            for (indice = horas.size() - 1; indice >= 0 && elegida == null; indice--) {
                candidata = hasta.toLocalDate().atTime(horas.get(indice));
                if (!candidata.isAfter(hasta)) {
                    elegida = candidata;
                }
            }
            if (elegida == null) {
                elegida = hasta.toLocalDate().minusDays(1).atTime(horas.get(horas.size() - 1));
            }
        }
        return elegida;
    }
}
