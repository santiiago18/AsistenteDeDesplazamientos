package com.miapp.movilidad.service.impl;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.miapp.movilidad.dto.UbicacionTransporte;
import com.miapp.movilidad.repository.gtfs.ParadaGtfs;
import com.miapp.movilidad.repository.gtfs.RedGtfs;
import com.miapp.movilidad.repository.gtfs.RedTransporteRepository;
import org.springframework.stereotype.Service;

@Service
public class UbicacionesTransporteService {
    private final RedTransporteRepository repositorio;

    public UbicacionesTransporteService(RedTransporteRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<UbicacionTransporte> sugerir(String texto) {
        String termino;
        List<Coincidencia> candidatas;
        List<UbicacionTransporte> resultado;
        String etiqueta;
        String nombre;
        boolean repetida;
        UbicacionTransporte punto;

        termino = normalizar(texto);
        candidatas = new ArrayList<>();
        resultado = new ArrayList<>();
        if (termino.length() >= 2 && termino.length() <= 120) {
            for (Map.Entry<RedGtfs, Map<String, ParadaGtfs>> red : repositorio.paradas().entrySet()) {
                for (ParadaGtfs parada : red.getValue().values()) {
                    nombre = normalizar(parada.getNombre());
                    if (nombre.contains(termino)) {
                        etiqueta = parada.getNombre() + " · " + red.getKey().getEtiqueta();
                        candidatas.add(new Coincidencia(new UbicacionTransporte(etiqueta, parada.getLatitud(),
                                parada.getLongitud()), parada.getId(), prioridad(nombre, termino)));
                    }
                }
            }
            candidatas.sort(Comparator.comparingInt(Coincidencia::orden).thenComparing(c -> c.punto.nombre()));
            for (Coincidencia candidata : candidatas) {
                repetida = resultado.stream().anyMatch(guardada -> guardada.nombre().equals(candidata.punto.nombre())
                        && ParadasCercanas.distancia(guardada.latitud(), guardada.longitud(),
                                candidata.punto.latitud(), candidata.punto.longitud()) < 250);
                if (!repetida) {
                    punto = identificar(candidata, resultado);
                    resultado.add(punto);
                    if (resultado.size() == 12) {
                        break;
                    }
                }
            }
        }
        return resultado;
    }

    private UbicacionTransporte identificar(Coincidencia candidata, List<UbicacionTransporte> resultado) {
        UbicacionTransporte punto;
        String codigo;

        punto = candidata.punto;
        if (resultado.stream().anyMatch(guardada -> guardada.nombre().equals(candidata.punto.nombre()))) {
            codigo = candidata.id.substring(candidata.id.lastIndexOf('_') + 1);
            punto = new UbicacionTransporte(punto.nombre() + " · parada " + codigo, punto.latitud(), punto.longitud());
        }
        return punto;
    }

    private int prioridad(String nombre, String termino) {
        if (nombre.equals(termino)) {
            return 0;
        }
        if (nombre.startsWith(termino) || nombre.endsWith("-" + termino) || nombre.contains("-" + termino + " ")) {
            return 1;
        }
        return 2;
    }

    private String normalizar(String texto) {
        return Normalizer.normalize(texto.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    private record Coincidencia(UbicacionTransporte punto, String id, int orden) {
    }
}
