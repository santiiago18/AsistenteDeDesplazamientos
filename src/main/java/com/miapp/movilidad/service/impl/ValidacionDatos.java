package com.miapp.movilidad.service.impl;

import com.miapp.movilidad.service.DatoIncorrectoException;

final class ValidacionDatos {
    private ValidacionDatos() {
    }

    static String textoObligatorio(String campo, String valor, int longitudMaxima) {
        String texto;

        if (valor == null || valor.isBlank()) {
            throw new DatoIncorrectoException(campo, "Completa este campo.");
        }
        texto = valor.strip();
        if (texto.length() > longitudMaxima) {
            throw new DatoIncorrectoException(campo, "El máximo es de " + longitudMaxima + " caracteres.");
        }
        return texto;
    }

    static void comprobarRango(String campo, Number valor, int minimo, int maximo) {
        double numero;

        if (valor == null) {
            throw new DatoIncorrectoException(campo, "Introduce un número.");
        }
        numero = valor.doubleValue();
        if (!Double.isFinite(numero) || numero < minimo || numero > maximo) {
            throw new DatoIncorrectoException(campo, "Introduce un valor entre " + minimo + " y " + maximo + ".");
        }
    }
}
