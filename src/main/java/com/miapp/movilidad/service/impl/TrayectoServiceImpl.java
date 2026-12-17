package com.miapp.movilidad.service.impl;

import java.util.List;
import java.util.Optional;
import com.miapp.movilidad.dto.TramoFormulario;
import com.miapp.movilidad.dto.TrayectoFormulario;
import com.miapp.movilidad.model.LineaTransporte;
import com.miapp.movilidad.model.TramoTrayecto;
import com.miapp.movilidad.model.Trayecto;
import com.miapp.movilidad.model.Usuario;
import com.miapp.movilidad.repository.TramoTrayectoRepository;
import com.miapp.movilidad.repository.TrayectoRepository;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.LineaTransporteService;
import com.miapp.movilidad.service.RegistroNoEncontradoException;
import com.miapp.movilidad.service.TrayectoService;
import com.miapp.movilidad.service.UsuarioService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrayectoServiceImpl implements TrayectoService {
    private final TrayectoRepository trayectos;
    private final TramoTrayectoRepository tramos;
    private final UsuarioService usuarios;
    private final LineaTransporteService lineas;

    public TrayectoServiceImpl(TrayectoRepository trayectos, TramoTrayectoRepository tramos,
                               UsuarioService usuarios, LineaTransporteService lineas) {
        this.trayectos = trayectos;
        this.tramos = tramos;
        this.usuarios = usuarios;
        this.lineas = lineas;
    }

    @Override
    public List<Trayecto> listar(Long usuarioId) {
        return trayectos.findByUsuarioIdOrderByNombreAsc(usuarioId);
    }

    @Override
    public Trayecto obtener(Long id) {
        return trayectos.findConDetalleById(id).orElseThrow(() -> new RegistroNoEncontradoException("El trayecto"));
    }

    @Override
    @Transactional
    public Long guardar(TrayectoFormulario formulario) {
        String nombre;
        String origen;
        String destino;
        Usuario usuario;
        Trayecto trayecto;

        nombre = ValidacionDatos.textoObligatorio("nombre", formulario.getNombre(), 120);
        origen = ValidacionDatos.textoObligatorio("origenNombre", formulario.getOrigenNombre(), 120);
        destino = ValidacionDatos.textoObligatorio("destinoNombre", formulario.getDestinoNombre(), 120);
        validarTrayecto(formulario);
        usuario = usuarios.obtener(formulario.getUsuarioId());
        if (formulario.getId() == null) {
            trayecto = new Trayecto(nombre, origen, formulario.getOrigenLat(), formulario.getOrigenLon(),
                    destino, formulario.getDestinoLat(), formulario.getDestinoLon(),
                    formulario.getHoraObjetivo(), formulario.getMinutosBase() == null ? 0 : formulario.getMinutosBase(), usuario);
            trayecto = trayectos.save(trayecto);
        } else {
            trayecto = buscarParaEditar(formulario.getId());
            trayecto.actualizar(nombre, origen, formulario.getOrigenLat(), formulario.getOrigenLon(),
                    destino, formulario.getDestinoLat(), formulario.getDestinoLon(),
                    formulario.getHoraObjetivo(), formulario.getMinutosBase() == null ? 0 : formulario.getMinutosBase(), usuario);
        }
        return trayecto.getId();
    }

    @Override
    @Transactional
    public void guardarTramo(Long trayectoId, Long tramoId, TramoFormulario formulario) {
        Trayecto trayecto;
        LineaTransporte linea;
        TramoTrayecto tramo;
        String salidas;

        trayecto = buscarParaEditar(trayectoId);
        validarTramo(trayectoId, tramoId, formulario);
        validarPlanTramo(formulario);
        salidas = HorarioTramo.normalizar(formulario.getSalidas());
        linea = lineas.obtener(formulario.getLineaId());
        if (tramoId == null) {
            tramo = trayecto.agregarTramo(linea, formulario.getOrden(), formulario.getMinutosTransbordo());
        } else {
            tramo = buscarTramo(trayectoId, tramoId);
            tramo.actualizar(linea, formulario.getOrden(), formulario.getMinutosTransbordo());
        }
        tramo.configurarPlan(formulario.getDuracionMinutos(), salidas, formulario.getParadaNombre(),
                formulario.getParadaLat(), formulario.getParadaLon());
    }

    private void validarPlanTramo(TramoFormulario formulario) {
        String nombre;
        boolean hayParada;

        if (formulario.getDuracionMinutos() != null) {
            ValidacionDatos.comprobarRango("duracionMinutos", formulario.getDuracionMinutos(), 1, 1440);
        }
        nombre = formulario.getParadaNombre();
        hayParada = (nombre != null && !nombre.isBlank())
                || formulario.getParadaLat() != null || formulario.getParadaLon() != null;
        if (hayParada) {
            nombre = ValidacionDatos.textoObligatorio("paradaNombre", nombre, 120);
            ValidacionDatos.comprobarRango("paradaLat", formulario.getParadaLat(), -85, 85);
            ValidacionDatos.comprobarRango("paradaLon", formulario.getParadaLon(), -180, 180);
            formulario.setParadaNombre(nombre);
        } else {
            formulario.setParadaNombre(null);
        }
    }

    @Override
    @Transactional
    public void eliminarTramo(Long trayectoId, Long tramoId) {
        Trayecto trayecto;
        TramoTrayecto tramo;

        trayecto = buscarParaEditar(trayectoId);
        tramo = buscarTramo(trayectoId, tramoId);
        trayecto.eliminarTramo(tramo);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        trayectos.delete(buscarParaEditar(id));
    }

    private Trayecto buscarParaEditar(Long id) {
        return trayectos.buscarParaEditar(id).orElseThrow(() -> new RegistroNoEncontradoException("El trayecto"));
    }

    @Override
    @Transactional
    public boolean alternarFavorito(Long id) {
        Trayecto trayecto;

        trayecto = obtener(id);
        trayecto.setFavorito(!trayecto.isFavorito());
        return trayecto.isFavorito();
    }

    private TramoTrayecto buscarTramo(Long trayectoId, Long tramoId) {
        return tramos.findByIdAndTrayectoId(tramoId, trayectoId)
                .orElseThrow(() -> new RegistroNoEncontradoException("El tramo"));
    }

    private void validarTrayecto(TrayectoFormulario formulario) {
        ValidacionDatos.comprobarRango("origenLat", formulario.getOrigenLat(), -90, 90);
        ValidacionDatos.comprobarRango("origenLon", formulario.getOrigenLon(), -180, 180);
        ValidacionDatos.comprobarRango("destinoLat", formulario.getDestinoLat(), -90, 90);
        ValidacionDatos.comprobarRango("destinoLon", formulario.getDestinoLon(), -180, 180);
        if (formulario.getMinutosBase() != null) {
            ValidacionDatos.comprobarRango("minutosBase", formulario.getMinutosBase(), 1, 1440);
        }
        if (formulario.getHoraObjetivo() == null) {
            throw new DatoIncorrectoException("horaObjetivo", "Indica la hora de llegada.");
        }
        if (formulario.getUsuarioId() == null) {
            throw new DatoIncorrectoException("usuarioId", "Selecciona un usuario.");
        }
    }

    private void validarTramo(Long trayectoId, Long tramoId, TramoFormulario formulario) {
        Optional<TramoTrayecto> existente;

        ValidacionDatos.comprobarRango("orden", formulario.getOrden(), 1, 999);
        ValidacionDatos.comprobarRango("minutosTransbordo", formulario.getMinutosTransbordo(), 0, 1440);
        if (formulario.getLineaId() == null) {
            throw new DatoIncorrectoException("lineaId", "Selecciona una línea.");
        }
        existente = tramos.findByTrayectoIdAndOrden(trayectoId, formulario.getOrden());
        if (existente.isPresent() && !existente.get().getId().equals(tramoId)) {
            throw new DatoIncorrectoException("orden", "Ya existe otro tramo en esa posición.");
        }
    }
}
