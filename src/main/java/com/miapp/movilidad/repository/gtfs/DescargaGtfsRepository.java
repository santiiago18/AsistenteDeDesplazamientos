package com.miapp.movilidad.repository.gtfs;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.HttpURLConnection;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.zip.ZipFile;
import org.springframework.stereotype.Repository;

@Repository
public class DescargaGtfsRepository {
    private static final long LIMITE_BYTES = 110L * 1024 * 1024;
    private static final long LIMITE_TIEMPO = Duration.ofSeconds(100).toNanos();
    private final RepositorioGtfs repositorio;

    public DescargaGtfsRepository(RepositorioGtfs repositorio) {
        this.repositorio = repositorio;
    }

    public synchronized void actualizar(RedGtfs red) throws IOException {
        Path destino;
        Path temporal;
        HttpURLConnection conexion;
        Throwable fallo;

        destino = repositorio.archivo(red);
        Files.createDirectories(destino.getParent());
        conexion = null;
        temporal = null;
        fallo = null;
        try {
            conexion = (HttpURLConnection) URI.create(red.getDescarga()).toURL().openConnection();
            conexion.setConnectTimeout(6000);
            conexion.setReadTimeout(10000);
            temporal = Files.createTempFile(destino.getParent(), red.getArchivo(), ".part");
            if (conexion.getResponseCode() != 200 || conexion.getContentLengthLong() > LIMITE_BYTES) {
                throw new IOException("El proveedor no devolvió un ZIP del tamaño esperado.");
            }
            copiar(conexion, temporal);
            validarZip(temporal);
            guardarZip(temporal, destino);
        } catch (IOException excepcion) {
            fallo = new IOException("No se pudo actualizar la red GTFS " + red + ": " + excepcion.getMessage(), excepcion);
            throw (IOException) fallo;
        } catch (RuntimeException | Error excepcion) {
            fallo = excepcion;
            throw excepcion;
        } finally {
            if (conexion != null) {
                conexion.disconnect();
            }
            if (temporal != null) {
                try {
                    Files.deleteIfExists(temporal);
                } catch (IOException excepcion) {
                    if (fallo != null) {
                        fallo.addSuppressed(excepcion);
                    } else {
                        throw new IOException("No se pudo eliminar el archivo temporal GTFS " + temporal + ": " + excepcion.getMessage(), excepcion);
                    }
                }
            }
        }
    }

    public synchronized void actualizarSiAntiguo(RedGtfs red, Instant ahora) throws IOException {
        Path ruta;

        ruta = repositorio.archivo(red);
        if (!Files.isRegularFile(ruta) || Files.size(ruta) == 0
                || Files.getLastModifiedTime(ruta).toInstant().plus(Duration.ofDays(1)).isBefore(ahora)) {
            actualizar(red);
        }
    }

    private void guardarZip(Path temporal, Path destino) throws IOException {
        try {
            Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException excepcion) {
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void copiar(HttpURLConnection conexion, Path archivo) throws IOException {
        byte[] buffer;
        int leidos;
        long total;
        long inicio;
        InputStream entrada;
        OutputStream salida;
        Throwable fallo;

        buffer = new byte[16384];
        total = 0;
        inicio = System.nanoTime();
        entrada = null;
        salida = null;
        fallo = null;
        try {
            entrada = conexion.getInputStream();
            salida = Files.newOutputStream(archivo);
            leidos = entrada.read(buffer);
            while (leidos != -1) {
                total += leidos;
                if (total > LIMITE_BYTES || System.nanoTime() - inicio > LIMITE_TIEMPO) {
                    throw new IOException("Se superó el límite de descarga del GTFS.");
                }
                salida.write(buffer, 0, leidos);
                leidos = entrada.read(buffer);
            }
        } catch (IOException excepcion) {
            fallo = new IOException("No se pudo copiar la descarga GTFS a " + archivo + ": " + excepcion.getMessage(), excepcion);
            throw (IOException) fallo;
        } catch (RuntimeException | Error excepcion) {
            fallo = excepcion;
            throw excepcion;
        } finally {
            try {
                cerrarRecurso(salida, fallo);
            } catch (IOException excepcion) {
                fallo = excepcion;
                throw excepcion;
            } finally {
                cerrarRecurso(entrada, fallo);
            }
        }
    }

    private void validarZip(Path archivo) throws IOException {
        ZipFile zip;
        Throwable fallo;

        zip = null;
        fallo = null;
        try {
            zip = new ZipFile(archivo.toFile());
            if (zip.getEntry("routes.txt") == null || zip.getEntry("trips.txt") == null
                    || zip.getEntry("stops.txt") == null || zip.getEntry("stop_times.txt") == null
                    || (zip.getEntry("calendar.txt") == null && zip.getEntry("calendar_dates.txt") == null)) {
                throw new IOException("El ZIP no tiene las tablas obligatorias de GTFS.");
            }
        } catch (IOException excepcion) {
            fallo = new IOException("No se pudo validar el archivo GTFS " + archivo + ": " + excepcion.getMessage(), excepcion);
            throw (IOException) fallo;
        } catch (RuntimeException | Error excepcion) {
            fallo = excepcion;
            throw excepcion;
        } finally {
            cerrarRecurso(zip, fallo);
        }
    }

    private void cerrarRecurso(java.io.Closeable recurso, Throwable falloOriginal) throws IOException {
        if (recurso != null) {
            try {
                recurso.close();
            } catch (IOException excepcion) {
                if (falloOriginal != null) {
                    falloOriginal.addSuppressed(excepcion);
                } else {
                    throw new IOException("No se pudo cerrar el recurso de la descarga GTFS: " + excepcion.getMessage(), excepcion);
                }
            }
        }
    }
}
