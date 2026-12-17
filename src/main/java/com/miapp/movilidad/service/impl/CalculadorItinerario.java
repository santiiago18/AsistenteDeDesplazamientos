package com.miapp.movilidad.service.impl;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import com.miapp.movilidad.dto.PasoPlan;
import com.miapp.movilidad.model.TramoTrayecto;
import com.miapp.movilidad.model.Trayecto;

@Component
class CalculadorItinerario {
    private static final long LIMITE_HORAS = 24;

    LocalDateTime calcularSalida(Trayecto trayecto, List<List<ConexionPublicada>> horarios,
                                 LocalDateTime objetivo, int margen) {
        LocalDateTime salida;
        int indice;

        salida = objetivo.minusMinutes(margen);
        if (horarios.isEmpty()) {
            salida = trayecto.getMinutosBase() > 0 ? salida.minusMinutes(trayecto.getMinutosBase()) : null;
        }
        for (indice = horarios.size() - 1; indice >= 0 && salida != null; indice--) {
            salida = ultimaSalida(horarios.get(indice), salida);
        }
        if (salida != null && salida.isBefore(objetivo.minusHours(LIMITE_HORAS))) {
            salida = null;
        }
        return salida;
    }

    List<PasoPlan> recorrer(Trayecto trayecto, List<List<ConexionPublicada>> horarios,
                           LocalDateTime salida, LocalDate ultimoDia, int margen) {
        List<PasoPlan> pasos;
        TramoTrayecto tramo;
        LocalDateTime cursor;
        Embarque elegido;
        String nombre;
        int indice;

        pasos = new ArrayList<>();
        cursor = salida;
        pasos.add(new PasoPlan("Salir", salida, trayecto.getOrigenNombre()));
        if (horarios.isEmpty()) {
            if (trayecto.getMinutosBase() > 0) cursor = cursor.plusMinutes(trayecto.getMinutosBase());
            else {
                cursor = null;
                pasos.add(new PasoPlan("Duración pendiente", null, "Busca una ruta o añade la duración habitual para calcular la salida."));
            }
        }
        for (indice = 0; indice < horarios.size() && cursor != null; indice++) {
            tramo = trayecto.getTramos().get(indice);
            nombre = tramo.getLineaTransporte().getCodigo();
            elegido = primeraLlegada(horarios.get(indice), cursor, ultimoDia);
            if (elegido == null) {
                pasos.add(new PasoPlan("Sin salida oficial disponible · " + nombre, null,
                        "Comprueba la fecha, la línea y las coordenadas de las paradas."));
                cursor = null;
            } else {
                agregarPasos(pasos, nombre, elegido);
                cursor = elegido.llegada;
            }
        }
        if (cursor != null) {
            cursor = cursor.plusMinutes(margen);
            pasos.add(new PasoPlan("Llegar", cursor, trayecto.getDestinoNombre()));
        }
        return pasos;
    }

    int calcularDuracionBase(Trayecto trayecto, List<List<ConexionPublicada>> horarios, LocalDateTime salida) {
        List<PasoPlan> pasos;
        LocalDateTime llegada;
        int minutos;

        minutos = trayecto.getMinutosBase();
        if (salida != null) {
            pasos = recorrer(trayecto, horarios, salida, salida.toLocalDate().plusDays(1), 0);
            llegada = pasos.get(pasos.size() - 1).getHora();
            if (llegada != null) {
                minutos = (int) Math.ceil(Duration.between(salida, llegada).getSeconds() / 60.0);
            }
        }
        return minutos;
    }

    private LocalDateTime ultimaSalida(List<ConexionPublicada> conexiones, LocalDateTime objetivo) {
        LocalDateTime elegida;
        LocalDateTime salida;

        elegida = null;
        for (ConexionPublicada conexion : conexiones) {
            salida = conexion.limiteAntes(objetivo);
            if (salida != null && (elegida == null || salida.isAfter(elegida))) {
                elegida = salida;
            }
        }
        return elegida;
    }

    private Embarque primeraLlegada(List<ConexionPublicada> conexiones, LocalDateTime desde, LocalDate ultimoDia) {
        Embarque elegida;
        LocalDateTime salida;
        LocalDateTime llegada;

        elegida = null;
        for (ConexionPublicada conexion : conexiones) {
            salida = conexion.embarqueDesde(desde);
            if (salida != null && !salida.toLocalDate().isAfter(ultimoDia)) {
                llegada = salida.plusSeconds(conexion.duracion).plusMinutes(conexion.salidaAPie);
                if (elegida == null || llegada.isBefore(elegida.llegada)) {
                    elegida = new Embarque(conexion, salida, llegada);
                }
            }
        }
        return elegida;
    }

    private void agregarPasos(List<PasoPlan> pasos, String linea, Embarque embarque) {
        ConexionPublicada conexion;
        String titulo;
        String detalle;

        conexion = embarque.conexion;
        titulo = "Coger " + linea;
        detalle = conexion.embarque + " → " + conexion.desembarque;
        if (!conexion.sentido.isBlank()) {
            detalle += " · dirección " + conexion.sentido;
        }
        if (!conexion.exacta) {
            titulo = "Embarque orientativo · " + linea;
            detalle += " · frecuencia publicada: " + (int) Math.ceil(conexion.intervalo / 60.0) + " min";
        }
        pasos.add(new PasoPlan(titulo, embarque.salida, detalle, conexion.fuente, conexion.ficha));
        pasos.add(new PasoPlan("Bajar", embarque.salida.plusSeconds(conexion.duracion), conexion.desembarque));
    }

    private static final class Embarque {
        private final ConexionPublicada conexion;
        private final LocalDateTime salida;
        private final LocalDateTime llegada;

        private Embarque(ConexionPublicada conexion, LocalDateTime salida, LocalDateTime llegada) {
            this.conexion = conexion;
            this.salida = salida;
            this.llegada = llegada;
        }
    }
}
