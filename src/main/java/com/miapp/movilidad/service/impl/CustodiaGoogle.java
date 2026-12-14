package com.miapp.movilidad.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CustodiaGoogle {
    private static final int NONCE_BYTES = 12;
    private final SecureRandom aleatorio = new SecureRandom();
    private final SecretKeySpec clave;

    public CustodiaGoogle(@Value("${app.google-calendar.client-secret}") String secreto) {
        clave = new SecretKeySpec(hash("asistente-agenda-google-v1:" + secreto), "AES");
    }

    public String nuevoIdentificador() {
        byte[] datos;

        datos = new byte[32];
        aleatorio.nextBytes(datos);
        return codificar(datos);
    }

    public String huella(String texto) {
        return codificar(hash(texto));
    }

    public boolean coincide(String esperado, String recibido) {
        return recibido != null && MessageDigest.isEqual(bytes(esperado), bytes(recibido));
    }

    public String cifrar(String contexto, String texto) {
        byte[] nonce;
        byte[] cifrado;
        byte[] datos;

        nonce = new byte[NONCE_BYTES];
        aleatorio.nextBytes(nonce);
        cifrado = procesar(Cipher.ENCRYPT_MODE, contexto, nonce, bytes(texto));
        datos = Arrays.copyOf(nonce, NONCE_BYTES + cifrado.length);
        System.arraycopy(cifrado, 0, datos, NONCE_BYTES, cifrado.length);
        return codificar(datos);
    }

    public String descifrar(String contexto, String texto) {
        byte[] datos;
        byte[] nonce;
        byte[] contenido;

        datos = Base64.getUrlDecoder().decode(texto);
        if (datos.length <= NONCE_BYTES) {
            throw new IllegalArgumentException("La credencial cifrada está incompleta.");
        }
        nonce = Arrays.copyOf(datos, NONCE_BYTES);
        contenido = Arrays.copyOfRange(datos, NONCE_BYTES, datos.length);
        return new String(procesar(Cipher.DECRYPT_MODE, contexto, nonce, contenido), StandardCharsets.UTF_8);
    }

    private byte[] procesar(int modo, String contexto, byte[] nonce, byte[] contenido) {
        Cipher cifrador;

        try {
            cifrador = Cipher.getInstance("AES/GCM/NoPadding");
            cifrador.init(modo, clave, new GCMParameterSpec(128, nonce));
            cifrador.updateAAD(bytes(contexto));
            return cifrador.doFinal(contenido);
        } catch (GeneralSecurityException excepcion) {
            throw new IllegalStateException("No se pudo procesar la credencial protegida.", excepcion);
        }
    }

    private byte[] hash(String texto) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes(texto));
        } catch (NoSuchAlgorithmException excepcion) {
            throw new IllegalStateException("SHA-256 no está disponible.", excepcion);
        }
    }

    private String codificar(byte[] datos) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(datos);
    }

    private byte[] bytes(String texto) {
        return texto.getBytes(StandardCharsets.UTF_8);
    }
}
