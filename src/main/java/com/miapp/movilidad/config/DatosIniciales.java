package com.miapp.movilidad.config;

import java.time.LocalTime;
import java.util.UUID;
import com.miapp.movilidad.model.LineaTransporte;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.model.Usuario;
import com.miapp.movilidad.repository.LineaTransporteRepository;
import com.miapp.movilidad.repository.TrayectoRepository;
import com.miapp.movilidad.repository.UsuarioRepository;
import com.miapp.movilidad.service.impl.CifradoContrasena;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DatosIniciales {
    private final UsuarioRepository usuarios;
    private final TrayectoRepository trayectos;
    private final LineaTransporteRepository lineas;
    private final CifradoContrasena cifrado;

    public DatosIniciales(UsuarioRepository usuarios, TrayectoRepository trayectos,
                          LineaTransporteRepository lineas, CifradoContrasena cifrado) {
        this.usuarios = usuarios;
        this.trayectos = trayectos;
        this.lineas = lineas;
        this.cifrado = cifrado;
    }

    @Transactional
    public void cargar() {
        if (usuarios.count() == 0) {
            crearDemostracion();
        }
    }

    private void crearDemostracion() {
        Usuario usuario;
        Trayecto trayecto;
        LineaTransporte autobus;

        usuario = usuarios.save(new Usuario("Usuario de ejemplo", "ejemplo@movilidad.local",
                cifrado.generarHash(UUID.randomUUID().toString()), null));
        autobus = obtenerLinea("627", "AUTOBUS", "Moncloa - Villanueva de la Cañada");
        obtenerLinea("Línea 10", "METRO", "Hospital Infanta Sofía - Puerta del Sur");
        trayecto = new Trayecto("Moncloa → UAX", "Intercambiador de Moncloa", 40.4350, -3.7194,
                "UAX Villanueva de la Cañada", 40.4504, -3.9893, LocalTime.of(8, 30), 35, usuario);
        trayecto.agregarTramo(autobus, 1, 0);
        trayectos.save(trayecto);
    }

    private LineaTransporte obtenerLinea(String codigo, String tipo, String descripcion) {
        return lineas.findByCodigoAndTipo(codigo, tipo)
                .orElseGet(() -> lineas.save(new LineaTransporte(codigo, tipo, descripcion)));
    }
}
