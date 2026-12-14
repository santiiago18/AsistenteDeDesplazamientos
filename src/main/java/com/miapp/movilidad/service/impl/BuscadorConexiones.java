package com.miapp.movilidad.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.miapp.movilidad.repository.gtfs.PasoGtfs;
import org.springframework.stereotype.Component;

@Component
class BuscadorConexiones {
    private static final int MAX_VEHICULOS = 4;

    Solucion buscar(List<ViajeRuta> viajes, ParadasCercanas paradas, List<ParadasCercanas.Cercana> origen,
                    List<ParadasCercanas.Cercana> destino, int momento, boolean haciaAtras) {
        return buscar(viajes, paradas, origen, destino, momento, MAX_VEHICULOS, haciaAtras);
    }

    Solucion buscar(List<ViajeRuta> viajes, ParadasCercanas paradas, List<ParadasCercanas.Cercana> origen,
                    List<ParadasCercanas.Cercana> destino, int momento, int maxVehiculos, boolean haciaAtras) {
        Map<ParadaRuta, Etiqueta> accesos;
        Map<ParadaRuta, Etiqueta> llegadas;
        Etiqueta mejor;
        int signo;
        int ronda;

        signo = haciaAtras ? -1 : 1;
        accesos = prepararAccesos(haciaAtras ? destino : origen, signo * momento);
        mejor = null;
        for (ronda = 0; ronda < Math.min(MAX_VEHICULOS, Math.max(1, maxVehiculos)) && !accesos.isEmpty(); ronda++) {
            llegadas = recorrerRed(viajes, accesos, signo);
            mejor = mejorDestino(mejor, llegadas, haciaAtras ? origen : destino);
            if (ronda < MAX_VEHICULOS - 1) {
                accesos = prepararTransbordos(llegadas, paradas);
            }
        }
        return reconstruir(mejor, haciaAtras);
    }

    private Map<ParadaRuta, Etiqueta> prepararAccesos(List<ParadasCercanas.Cercana> puntos, int momento) {
        Map<ParadaRuta, Etiqueta> accesos;

        accesos = new HashMap<>();
        for (ParadasCercanas.Cercana punto : puntos) {
            guardarMejor(accesos, punto.parada(), momento + punto.segundos(), null);
        }
        return accesos;
    }

    private Map<ParadaRuta, Etiqueta> recorrerRed(List<ViajeRuta> viajes, Map<ParadaRuta, Etiqueta> accesos, int signo) {
        Map<ParadaRuta, Etiqueta> llegadas;

        llegadas = new HashMap<>();
        for (ViajeRuta viaje : viajes) {
            if (!viaje.cancelado()) {
                recorrerViaje(viaje, accesos, llegadas, signo);
            }
        }
        return llegadas;
    }

    private void recorrerViaje(ViajeRuta viaje, Map<ParadaRuta, Etiqueta> accesos,
                               Map<ParadaRuta, Etiqueta> llegadas, int signo) {
        List<PasoGtfs> pasos;
        PasoGtfs embarque;
        PasoGtfs paso;
        ParadaRuta parada;
        Etiqueta previo;
        Etiqueta acceso;
        int indice;
        int momento;
        boolean atras;

        pasos = viaje.horario().pasos();
        embarque = null;
        previo = null;
        atras = signo < 0;
        indice = atras ? pasos.size() - 1 : 0;
        for (; indice >= 0 && indice < pasos.size(); indice += signo) {
            paso = pasos.get(indice);
            parada = viaje.paradas().get(paso.getParadaId());
            if (embarque != null && (atras ? viaje.permiteSubir(paso) : viaje.permiteBajar(paso))) {
                momento = atras ? -viaje.limiteEmbarque(paso) : viaje.llegada(paso);
                registrarLlegada(llegadas, parada, momento, viaje, embarque, paso, previo, atras);
            }
            acceso = accesos.get(parada);
            if (acceso != null && embarque == null
                    && (atras ? viaje.permiteBajar(paso) : viaje.permiteSubir(paso))
                    && acceso.momento <= (atras ? -viaje.llegada(paso) : viaje.limiteEmbarque(paso))) {
                embarque = paso;
                previo = acceso;
            }
        }
    }

    private void registrarLlegada(Map<ParadaRuta, Etiqueta> llegadas, ParadaRuta parada, int momento, ViajeRuta viaje,
                                  PasoGtfs embarque, PasoGtfs bajada, Etiqueta previo, boolean atras) {
        Etiqueta anterior;
        Tramo tramo;

        anterior = llegadas.get(parada);
        if (anterior == null || momento < anterior.momento) {
            tramo = atras ? new Tramo(viaje, bajada, embarque) : new Tramo(viaje, embarque, bajada);
            llegadas.put(parada, new Etiqueta(momento, new Enlace(tramo, previo.enlace)));
        }
    }

    private Etiqueta mejorDestino(Etiqueta mejor, Map<ParadaRuta, Etiqueta> llegadas,
                                  List<ParadasCercanas.Cercana> destino) {
        Etiqueta resultado;
        Etiqueta llegada;
        int momento;

        resultado = mejor;
        for (ParadasCercanas.Cercana punto : destino) {
            llegada = llegadas.get(punto.parada());
            if (llegada != null) {
                momento = llegada.momento + punto.segundos();
                if (resultado == null || momento < resultado.momento) {
                    resultado = new Etiqueta(momento, llegada.enlace);
                }
            }
        }
        return resultado;
    }

    private Map<ParadaRuta, Etiqueta> prepararTransbordos(Map<ParadaRuta, Etiqueta> llegadas, ParadasCercanas paradas) {
        Map<ParadaRuta, Etiqueta> transbordos;
        Etiqueta llegada;

        transbordos = new HashMap<>();
        for (Map.Entry<ParadaRuta, Etiqueta> entrada : llegadas.entrySet()) {
            llegada = entrada.getValue();
            for (ParadasCercanas.Cercana punto : paradas.transbordos(entrada.getKey())) {
                guardarMejor(transbordos, punto.parada(),
                        llegada.momento + punto.segundos() + ParadasCercanas.MARGEN_TRANSBORDO, llegada.enlace);
            }
        }
        return transbordos;
    }

    private void guardarMejor(Map<ParadaRuta, Etiqueta> etiquetas, ParadaRuta parada, int momento, Enlace enlace) {
        Etiqueta anterior;

        anterior = etiquetas.get(parada);
        if (anterior == null || momento < anterior.momento) {
            etiquetas.put(parada, new Etiqueta(momento, enlace));
        }
    }

    private Solucion reconstruir(Etiqueta mejor, boolean atras) {
        List<Tramo> tramos;
        Enlace enlace;

        tramos = new ArrayList<>();
        if (mejor == null) {
            return null;
        }
        for (enlace = mejor.enlace; enlace != null; enlace = enlace.previo) {
            tramos.add(enlace.tramo);
        }
        if (!atras) {
            Collections.reverse(tramos);
        }
        return new Solucion(List.copyOf(tramos), atras ? -mejor.momento : mejor.momento);
    }

    record Tramo(ViajeRuta viaje, PasoGtfs subir, PasoGtfs bajar) {
        ParadaRuta origen() {
            return viaje.paradas().get(subir.getParadaId());
        }

        ParadaRuta destino() {
            return viaje.paradas().get(bajar.getParadaId());
        }

        int salida() {
            return viaje.salida(subir);
        }

        int limiteEmbarque() {
            return viaje.limiteEmbarque(subir);
        }

        int llegada() {
            return viaje.llegada(bajar);
        }
    }

    record Solucion(List<Tramo> tramos, int momento) {
    }

    private record Etiqueta(int momento, Enlace enlace) {
    }

    private record Enlace(Tramo tramo, Enlace previo) {
    }
}
