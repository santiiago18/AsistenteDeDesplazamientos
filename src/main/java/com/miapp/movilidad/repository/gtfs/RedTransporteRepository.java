package com.miapp.movilidad.repository.gtfs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

@Repository
public class RedTransporteRepository {
    private static final Logger LOG = LoggerFactory.getLogger(RedTransporteRepository.class);
    private final RepositorioGtfs archivos;
    private final LectorRedGtfs lector = new LectorRedGtfs();
    private final Map<RedGtfs, Catalogo> catalogos = new EnumMap<>(RedGtfs.class);
    private final Map<RedGtfs, Ventana> ventanas = new EnumMap<>(RedGtfs.class);

    public RedTransporteRepository(RepositorioGtfs archivos) {
        this.archivos = archivos;
    }

    public synchronized List<DatosRed> consultar(LocalDate fecha, int desde, int hasta) {
        List<DatosRed> datos;
        Catalogo catalogo;
        Ventana ventana;

        datos = new ArrayList<>();
        for (RedGtfs red : RedGtfs.values()) {
            try {
                catalogo = cargarCatalogo(red);
                if (catalogo != null) {
                    ventana = ventanas.get(red);
                    if (ventana == null || !ventana.cubre(fecha, desde, hasta, catalogo.version)) {
                        ventana = new Ventana(fecha, desde, hasta, catalogo.version,
                                lector.leer(archivos.archivo(red), red, fecha, desde, hasta, catalogo.paradas));
                        ventanas.put(red, ventana);
                    }
                    datos.add(ventana.datos);
                }
            } catch (IOException | IllegalArgumentException | DateTimeException excepcion) {
                LOG.warn("No se pudo cargar la red GTFS de {}.", red, excepcion);
            }
        }
        return List.copyOf(datos);
    }

    public synchronized Map<RedGtfs, Map<String, ParadaGtfs>> paradas() {
        Map<RedGtfs, Map<String, ParadaGtfs>> resultado;
        Catalogo catalogo;

        resultado = new EnumMap<>(RedGtfs.class);
        for (RedGtfs red : RedGtfs.values()) {
            try {
                catalogo = cargarCatalogo(red);
                if (catalogo != null) {
                    resultado.put(red, catalogo.paradas);
                }
            } catch (IOException | IllegalArgumentException excepcion) {
                LOG.warn("No se pudieron cargar las paradas de {}.", red, excepcion);
            }
        }
        return resultado;
    }

    public synchronized List<LineaPublicada> lineas() {
        List<LineaPublicada> lineas;
        Catalogo catalogo;

        lineas = new ArrayList<>();
        for (RedGtfs red : RedGtfs.values()) {
            try {
                catalogo = cargarCatalogo(red);
                if (catalogo != null) {
                    lineas.addAll(catalogo.lineas);
                }
            } catch (IOException | IllegalArgumentException excepcion) {
                LOG.warn("No se pudo cargar el catálogo de {}.", red, excepcion);
            }
        }
        return List.copyOf(lineas);
    }

    private Catalogo cargarCatalogo(RedGtfs red) throws IOException {
        Path ruta;
        Catalogo catalogo;
        FileTime version;

        ruta = archivos.archivo(red);
        catalogo = null;
        if (Files.isRegularFile(ruta)) {
            version = Files.getLastModifiedTime(ruta);
            catalogo = catalogos.get(red);
            if (catalogo == null || !catalogo.version.equals(version)) {
                catalogo = new Catalogo(version, lector.leerParadas(ruta), lector.catalogar(ruta, red));
                catalogos.put(red, catalogo);
                ventanas.remove(red);
            }
        } else {
            catalogos.remove(red);
            ventanas.remove(red);
        }
        return catalogo;
    }

    private record Catalogo(FileTime version, Map<String, ParadaGtfs> paradas, List<LineaPublicada> lineas) {
    }

    private record Ventana(LocalDate fecha, int desde, int hasta, FileTime version, DatosRed datos) {
        boolean cubre(LocalDate fecha, int desde, int hasta, FileTime version) {
            return this.fecha.equals(fecha) && this.desde <= desde && this.hasta >= hasta
                    && this.version.equals(version);
        }
    }
}
