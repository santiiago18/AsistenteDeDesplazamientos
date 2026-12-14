package com.miapp.movilidad.service.impl;

import java.text.Normalizer;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import com.miapp.movilidad.dto.UbicacionTransporte;
import com.miapp.movilidad.repository.CartoCiudadRepository;
import org.springframework.stereotype.Service;

@Service
public class LugaresService {
    private static final List<Lugar> REFERENCIAS = List.of(
            new Lugar(new UbicacionTransporte("UAX · Campus de Villanueva de la Cañada", 40.45194444, -3.98444444),
                    "universidad alfonso x el sabio uax villanueva de la canada avenida de la universidad 1"),
            new Lugar(new UbicacionTransporte("Sevilla la Nueva · Centro", 40.347330, -4.027118), "sevilla la nueva"),
            new Lugar(new UbicacionTransporte("Madrid · Puerta del Sol", 40.41691, -3.70354), "madrid puerta del sol"));
    private final Map<String, Consulta> cache = new LinkedHashMap<>(32, 0.75f, true);
    private final CartoCiudadRepository cartografia;
    private final UbicacionesTransporteService paradas;
    private final Clock reloj;

    public LugaresService(CartoCiudadRepository cartografia, UbicacionesTransporteService paradas, Clock reloj) {
        this.cartografia = cartografia;
        this.paradas = paradas;
        this.reloj = reloj;
    }

    public List<UbicacionTransporte> buscar(String texto) {
        List<UbicacionTransporte> resultados;
        List<UbicacionTransporte> candidatos;
        String consulta;

        consulta = normalizar(texto);
        resultados = new ArrayList<>();
        if (consulta.length() >= 2 && consulta.length() <= 180) {
            for (Lugar referencia : REFERENCIAS) {
                if (referencia.alias.contains(consulta) || normalizar(referencia.punto.nombre()).contains(consulta)) {
                    resultados.add(referencia.punto);
                }
            }
            if (consulta.length() >= 3 && !coincideReferenciaExacta(consulta)) {
                candidatos = obtenerCartografia(texto.strip(), consulta);
                agregar(resultados, candidatos);
            }
            agregar(resultados, paradas.sugerir(texto));
        }
        return List.copyOf(resultados);
    }

    public Optional<UbicacionTransporte> resolverEvento(String nombre) {
        String consulta;
        List<UbicacionTransporte> candidatos;

        consulta = normalizar(nombre);
        if (consulta.length() < 3 || consulta.contains("http") || consulta.length() > 180) {
            return Optional.empty();
        }
        for (Lugar lugar : REFERENCIAS) {
            if (consulta.equals(normalizar(lugar.punto.nombre())) || (lugar == REFERENCIAS.get(0)
                    && (consulta.equals("uax") || (consulta.contains("villanueva")
                    && (consulta.contains("uax") || consulta.contains("alfonso x")))))
                    || consulta.equals(lugar.alias)) {
                return Optional.of(lugar.punto);
            }
        }
        candidatos = obtenerCartografia(nombre, consulta);
        return candidatos.stream().filter(punto -> normalizar(punto.nombre()).equals(consulta)).findFirst();
    }

    private boolean coincideReferenciaExacta(String consulta) {
        return "uax".equals(consulta) || REFERENCIAS.stream().anyMatch(lugar -> lugar.alias.equals(consulta)
                || normalizar(lugar.punto.nombre()).equals(consulta));
    }

    private List<UbicacionTransporte> obtenerCartografia(String texto, String clave) {
        Consulta guardada;
        List<UbicacionTransporte> datos;

        synchronized (cache) {
            guardada = cache.get(clave);
            if (guardada != null && reloj.instant().isBefore(guardada.caduca)) {
                return guardada.puntos;
            }
        }
        datos = List.copyOf(cartografia.buscar(texto));
        synchronized (cache) {
            cache.put(clave, new Consulta(reloj.instant().plusSeconds(datos.isEmpty() ? 120 : 1800), datos));
            if (cache.size() > 250) {
                cache.remove(cache.keySet().iterator().next());
            }
        }
        return datos;
    }

    private void agregar(List<UbicacionTransporte> resultados, List<UbicacionTransporte> candidatos) {
        for (UbicacionTransporte candidato : candidatos) {
            if (resultados.size() >= 12) {
                break;
            }
            if (resultados.stream().noneMatch(punto -> punto.nombre().equalsIgnoreCase(candidato.nombre()))) {
                resultados.add(candidato);
            }
        }
    }

    private String normalizar(String texto) {
        return Normalizer.normalize(texto.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    private record Lugar(UbicacionTransporte punto, String alias) {
    }

    private record Consulta(Instant caduca, List<UbicacionTransporte> puntos) {
    }
}
