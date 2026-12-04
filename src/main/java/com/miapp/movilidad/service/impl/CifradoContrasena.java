package com.miapp.movilidad.service.impl;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.stereotype.Component;

@Component
public class CifradoContrasena {
    private static final int ITERACIONES = 600_000;
    private static final int BITS_HASH = 256;
    private final SecureRandom generador = new SecureRandom();

    public String generarHash(String contrasena) {
        byte[] sal;
        byte[] hash;
        PBEKeySpec parametros;
        Base64.Encoder codificador;
        String resultado;

        sal = new byte[16];
        generador.nextBytes(sal);
        parametros = new PBEKeySpec(contrasena.toCharArray(), sal, ITERACIONES, BITS_HASH);
        try {
            hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(parametros).getEncoded();
            codificador = Base64.getEncoder();
            resultado = "pbkdf2-sha256$" + ITERACIONES + "$"
                    + codificador.encodeToString(sal) + "$" + codificador.encodeToString(hash);
        } catch (GeneralSecurityException excepcion) {
            throw new IllegalStateException("No se pudo generar el hash de la contraseña.", excepcion);
        } finally {
            parametros.clearPassword();
        }
        return resultado;
    }
}
