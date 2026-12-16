package com.miapp.movilidad.service.impl;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import com.miapp.movilidad.dto.UsuarioFormulario;
import com.miapp.movilidad.model.Usuario;
import com.miapp.movilidad.repository.UsuarioRepository;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.RegistroNoEncontradoException;
import com.miapp.movilidad.service.UsuarioService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioServiceImpl implements UsuarioService {
    private static final Pattern FORMATO_EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    private final UsuarioRepository usuarios;
    private final CifradoContrasena cifrado;
    private final com.miapp.movilidad.repository.VinculoGoogleRepository vinculos;

    public UsuarioServiceImpl(UsuarioRepository usuarios, CifradoContrasena cifrado,
                              com.miapp.movilidad.repository.VinculoGoogleRepository vinculos) {
        this.vinculos = vinculos;
        this.usuarios = usuarios;
        this.cifrado = cifrado;
    }

    @Override
    public List<Usuario> listar() {
        return usuarios.findAllByOrderByNombreAsc();
    }

    @Override
    public Usuario obtener(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RegistroNoEncontradoException("El usuario"));
    }

    @Override
    @Transactional
    public void guardar(UsuarioFormulario formulario) {
        Long id;
        String nombre;
        String email;
        String url;
        String contrasena;
        Usuario usuario;

        id = formulario.getId();
        nombre = ValidacionDatos.textoObligatorio("nombre", formulario.getNombre(), 100);
        email = validarEmail(formulario.getEmail(), id);
        url = validarCalendario(formulario.getUrlCalendarioIcs());
        contrasena = formulario.getContrasena();
        validarContrasena(contrasena, id == null);

        if (id == null) {
            usuario = new Usuario(nombre, email, cifrado.generarHash(contrasena), url);
            usuarios.save(usuario);
        } else {
            usuario = obtener(id);
            usuario.actualizar(nombre, email, url);
            if (contrasena != null && !contrasena.isEmpty()) {
                usuario.cambiarContrasena(cifrado.generarHash(contrasena));
            }
        }
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        vinculos.deleteByUsuarioId(id);
        usuarios.delete(obtener(id));
    }

    private String validarEmail(String valor, Long id) {
        String email;
        boolean duplicado;

        email = ValidacionDatos.textoObligatorio("email", valor, 255).toLowerCase(Locale.ROOT);
        if (!FORMATO_EMAIL.matcher(email).matches()) {
            throw new DatoIncorrectoException("email", "Introduce una dirección de correo válida.");
        }
        if (id == null) {
            duplicado = usuarios.existsByEmail(email);
        } else {
            duplicado = usuarios.existsByEmailAndIdNot(email, id);
        }
        if (duplicado) {
            throw new DatoIncorrectoException("email", "Ese correo ya está registrado.");
        }
        return email;
    }

    private String validarCalendario(String url) {
        String calendario;

        calendario = null;
        if (url != null && !url.isBlank()) {
            calendario = ValidacionDatos.textoObligatorio("urlCalendarioIcs", url, 1000);
            if (!calendario.startsWith("https://")) {
                throw new DatoIncorrectoException("urlCalendarioIcs", "El enlace debe empezar por https://.");
            }
        }
        return calendario;
    }

    private void validarContrasena(String contrasena, boolean obligatoria) {
        boolean vacia;

        vacia = contrasena == null || contrasena.isEmpty();
        if (obligatoria && vacia) {
            throw new DatoIncorrectoException("contrasena", "Introduce una contraseña.");
        }
        if (!vacia && (contrasena.isBlank() || contrasena.length() < 8 || contrasena.length() > 128)) {
            throw new DatoIncorrectoException("contrasena", "La contraseña debe tener entre 8 y 128 caracteres.");
        }
    }
}
