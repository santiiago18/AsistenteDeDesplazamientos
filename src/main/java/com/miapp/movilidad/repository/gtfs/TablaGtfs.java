package com.miapp.movilidad.repository.gtfs;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class TablaGtfs {
    private TablaGtfs() {
    }

    static void leer(ZipFile zip, String nombre, boolean obligatoria, LecturaFila lectura) throws IOException {
        ZipEntry entrada;
        Map<String, Integer> columnas;
        String[] cabeceras;
        Integer indice;
        String linea;

        entrada = zip.getEntry(nombre);
        if (entrada == null && obligatoria) {
            throw new IOException("Falta " + nombre + " en el GTFS.");
        }
        if (entrada != null) {
            try (BufferedReader lector = new BufferedReader(new InputStreamReader(zip.getInputStream(entrada),
                    StandardCharsets.UTF_8))) {
                linea = lector.readLine();
                if (linea == null) {
                    throw new IOException("La tabla " + nombre + " está vacía.");
                }
                cabeceras = separar(linea.replace("\uFEFF", ""));
                columnas = new HashMap<>();
                for (indice = 0; indice < cabeceras.length; indice++) {
                    columnas.put(cabeceras[indice].strip(), indice);
                }
                linea = lector.readLine();
                while (linea != null) {
                    if (!linea.isBlank()) {
                        lectura.leer(columnas, separar(linea));
                    }
                    linea = lector.readLine();
                }
            }
        }
    }

    static String campo(Map<String, Integer> columnas, String[] valores, String nombre) {
        Integer indice;
        String valor;

        indice = columnas.get(nombre);
        valor = "";
        if (indice != null && indice < valores.length) {
            valor = valores[indice];
        }
        return valor;
    }

    private static String[] separar(String linea) throws IOException {
        String[] resultado;
        List<String> campos;
        StringBuilder campo;
        boolean entreComillas;
        int indice;
        char caracter;

        if (linea.indexOf('"') < 0) {
            resultado = linea.split(",", -1);
        } else {
            campos = new ArrayList<>();
            campo = new StringBuilder();
            entreComillas = false;
            for (indice = 0; indice < linea.length(); indice++) {
                caracter = linea.charAt(indice);
                if (caracter == '"') {
                    if (entreComillas && indice + 1 < linea.length() && linea.charAt(indice + 1) == '"') {
                        campo.append('"');
                        indice++;
                    } else {
                        entreComillas = !entreComillas;
                    }
                } else if (caracter == ',' && !entreComillas) {
                    campos.add(campo.toString());
                    campo.setLength(0);
                } else {
                    campo.append(caracter);
                }
            }
            if (entreComillas) {
                throw new IOException("Fila GTFS con comillas sin cerrar.");
            }
            campos.add(campo.toString());
            resultado = campos.toArray(String[]::new);
        }
        return resultado;
    }

    @FunctionalInterface
    interface LecturaFila {
        void leer(Map<String, Integer> columnas, String[] valores);
    }
}
