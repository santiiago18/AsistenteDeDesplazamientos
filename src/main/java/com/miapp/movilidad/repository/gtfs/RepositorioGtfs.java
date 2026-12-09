package com.miapp.movilidad.repository.gtfs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

@Repository
public class RepositorioGtfs {
    private static final Logger LOG = LoggerFactory.getLogger(RepositorioGtfs.class);
    private static final int CAPACIDAD = 16;

    private final Path directorio;
    private final Map<String, LineaGtfs> cache = new LinkedHashMap<>(16, 0.75f, true);
    private final LectorGtfs lector = new LectorGtfs();

    public RepositorioGtfs(@Value("${app.gtfs.directorio:datos/gtfs}") String directorio) {
        this.directorio = Path.of(directorio);
    }

    public synchronized LineaGtfs buscar(RedGtfs red, String codigo) {
        Path archivo;
        String clave;
        LineaGtfs linea;

        archivo = directorio.resolve(red.getArchivo() + ".zip");
        linea = null;
        if (Files.isRegularFile(archivo)) {
            try {
                clave = red.name() + ":" + normalizar(codigo) + ":" + Files.getLastModifiedTime(archivo).toMillis();
                linea = cache.get(clave);
                if (linea == null) {
                    linea = lector.leer(archivo, red, normalizar(codigo));
                    cache.put(clave, linea);
                    if (cache.size() > CAPACIDAD) {
                        cache.remove(cache.keySet().iterator().next());
                    }
                }
            } catch (IOException | IllegalArgumentException | DateTimeException excepcion) {
                LOG.warn("No se pudo leer el GTFS de {} para la línea {}.", red, codigo, excepcion);
            }
        }
        return linea;
    }

    public Path archivo(RedGtfs red) {
        return directorio.resolve(red.getArchivo() + ".zip");
    }

    static String normalizar(String codigo) {
        String normalizado;

        normalizado = codigo.toUpperCase(Locale.ROOT).replaceFirst("^L[IÍ]NEA\\s*", "")
                .replaceAll("[^A-Z0-9]", "");
        if (normalizado.matches("L[0-9]+")) {
            normalizado = normalizado.substring(1);
        }
        return normalizado;
    }
}
