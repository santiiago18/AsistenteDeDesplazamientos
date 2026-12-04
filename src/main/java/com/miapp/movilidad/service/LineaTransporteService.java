package com.miapp.movilidad.service;

import java.util.List;
import com.miapp.movilidad.dto.LineaFormulario;
import com.miapp.movilidad.model.LineaTransporte;

public interface LineaTransporteService {
    List<LineaTransporte> listar();

    LineaTransporte obtener(Long id);

    void guardar(LineaFormulario formulario);

    void eliminar(Long id);
}
