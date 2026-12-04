package com.miapp.movilidad.service;

import java.util.List;
import com.miapp.movilidad.dto.UsuarioFormulario;
import com.miapp.movilidad.model.Usuario;

public interface UsuarioService {
    List<Usuario> listar();

    Usuario obtener(Long id);

    void guardar(UsuarioFormulario formulario);

    void eliminar(Long id);
}
