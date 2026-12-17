package com.miapp.movilidad.service;

import java.util.List;
import com.miapp.movilidad.dto.TramoFormulario;
import com.miapp.movilidad.dto.TrayectoFormulario;
import com.miapp.movilidad.model.Trayecto;

public interface TrayectoService {
    List<Trayecto> listar(Long usuarioId);

    Trayecto obtener(Long id);

    Long guardar(TrayectoFormulario formulario);

    void guardarTramo(Long trayectoId, Long tramoId, TramoFormulario formulario);

    void eliminarTramo(Long trayectoId, Long tramoId);

    boolean alternarFavorito(Long id);

    void eliminar(Long id);
}
