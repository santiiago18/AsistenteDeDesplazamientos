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

        destino = repositorio.archivo(red);
        Files.createDirectories(destino.getParent());
        conexion = (HttpURLConnection) URI.create(red.getDescarga()).toURL().openConnection();
        conexion.setConnectTimeout(6000);
        conexion.setReadTimeout(10000);
        temporal = Files.createTempFile(destino.getParent(), red.getArchivo(), ".part");
        try {
            if (conexion.getResponseCode() != 200 || conexion.getContentLengthLong() > LIMITE_BYTES) {
                throw new IOException("El proveedor no devolvió un ZIP del tamaño esperado.");
            }
            copiar(conexion, temporal);
            validarZip(temporal);
            guardarZip(temporal, destino);
        } finally {
            conexion.disconnect();
            Files.deleteIfExists(temporal);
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

        buffer = new byte[16384];
        total = 0;
        inicio = System.nanoTime();
        try (InputStream entrada = conexion.getInputStream(); OutputStream salida = Files.newOutputStream(archivo)) {
            leidos = entrada.read(buffer);
            while (leidos != -1) {
                total += leidos;
                if (total > LIMITE_BYTES || System.nanoTime() - inicio > LIMITE_TIEMPO) {
                    throw new IOException("Se superó el límite de descarga del GTFS.");
                }
                salida.write(buffer, 0, leidos);
                leidos = entrada.read(buffer);
            }
        }
    }

    private void validarZip(Path archivo) throws IOException {
        try (ZipFile zip = new ZipFile(archivo.toFile())) {
            if (zip.getEntry("routes.txt") == null || zip.getEntry("trips.txt") == null
                    || zip.getEntry("stops.txt") == null || zip.getEntry("stop_times.txt") == null
                    || (zip.getEntry("calendar.txt") == null && zip.getEntry("calendar_dates.txt") == null)) {
                throw new IOException("El ZIP no tiene las tablas obligatorias de GTFS.");
            }
        }
    }
}
