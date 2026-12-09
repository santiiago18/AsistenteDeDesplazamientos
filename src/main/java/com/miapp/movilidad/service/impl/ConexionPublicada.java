package com.miapp.movilidad.service.impl;

import java.time.Duration;
import java.time.LocalDateTime;

final class ConexionPublicada {
    final LocalDateTime inicio;
    final LocalDateTime fin;
    final int intervalo;
    final boolean exacta;
    final int duracion;
    final int acceso;
    final int salidaAPie;
    final String embarque;
    final String desembarque;
    final String sentido;
    final String fuente;
    final String ficha;

    ConexionPublicada(LocalDateTime inicio, LocalDateTime fin, int intervalo, boolean exacta, int duracion,
                       int acceso, int salidaAPie, String embarque, String desembarque, String sentido,
                       String fuente, String ficha) {
        this.inicio = inicio;
        this.fin = fin;
        this.intervalo = intervalo;
        this.exacta = exacta;
        this.duracion = duracion;
        this.acceso = acceso;
        this.salidaAPie = salidaAPie;
        this.embarque = embarque;
        this.desembarque = desembarque;
        this.sentido = sentido;
        this.fuente = fuente;
        this.ficha = ficha;
    }

    LocalDateTime embarqueDesde(LocalDateTime disponible) {
        LocalDateTime horario;
        long diferencia;
        long saltos;

        disponible = disponible.plusMinutes(acceso);
        horario = null;
        if (fin == null) {
            if (!inicio.isBefore(disponible)) {
                horario = inicio;
            }
        } else if (exacta) {
            diferencia = Math.max(0, Duration.between(inicio, disponible).toMillis());
            saltos = (diferencia + intervalo * 1000L - 1) / (intervalo * 1000L);
            horario = inicio.plusSeconds(saltos * intervalo);
        } else {
            horario = inicio;
            if (disponible.isAfter(inicio)) {
                horario = disponible;
            }
            horario = horario.plusSeconds(intervalo);
        }
        if (horario != null && fin != null && !horario.isBefore(fin)) {
            horario = null;
        }
        return horario;
    }

    LocalDateTime limiteAntes(LocalDateTime objetivo) {
        LocalDateTime limite;
        LocalDateTime compatible;
        long segundos;

        compatible = objetivo.minusSeconds(duracion).minusMinutes(salidaAPie);
        limite = null;
        if (fin == null) {
            if (!inicio.isAfter(compatible)) {
                limite = inicio;
            }
        } else {
            if (!compatible.isBefore(fin)) {
                compatible = fin.minusSeconds(1);
            }
            if (exacta && !compatible.isBefore(inicio)) {
                segundos = Duration.between(inicio, compatible).getSeconds();
                limite = inicio.plusSeconds(segundos / intervalo * intervalo);
            } else if (!exacta && !compatible.isBefore(inicio.plusSeconds(intervalo))) {
                limite = compatible.minusSeconds(intervalo);
            }
        }
        if (limite != null) {
            limite = limite.minusMinutes(acceso);
        }
        return limite;
    }
}
