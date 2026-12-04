package com.miapp.movilidad.service.impl;

import java.util.List;
import java.util.Set;
import com.miapp.movilidad.dto.LineaFormulario;
import com.miapp.movilidad.model.LineaTransporte;
import com.miapp.movilidad.repository.LineaTransporteRepository;
import com.miapp.movilidad.repository.TramoTrayectoRepository;
import com.miapp.movilidad.service.DatoIncorrectoException;
import com.miapp.movilidad.service.LineaTransporteService;
import com.miapp.movilidad.service.RegistroNoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LineaTransporteServiceImpl implements LineaTransporteService {
    private static final Set<String> TIPOS = Set.of("AUTOBUS", "METRO", "CERCANIAS");
    private final LineaTransporteRepository lineas;
    private final TramoTrayectoRepository tramos;

    public LineaTransporteServiceImpl(LineaTransporteRepository lineas, TramoTrayectoRepository tramos) {
        this.lineas = lineas;
        this.tramos = tramos;
    }

    @Override
    public List<LineaTransporte> listar() {
        return lineas.findAllByOrderByTipoAscCodigoAsc();
    }

    @Override
    public LineaTransporte obtener(Long id) {
        return lineas.findById(id).orElseThrow(() -> new RegistroNoEncontradoException("La línea"));
    }

    @Override
    @Transactional
    public void guardar(LineaFormulario formulario) {
        String codigo;
        String tipo;
        String descripcion;
        LineaTransporte linea;

        codigo = ValidacionDatos.textoObligatorio("codigo", formulario.getCodigo(), 40);
        tipo = ValidacionDatos.textoObligatorio("tipo", formulario.getTipo(), 20);
        descripcion = ValidacionDatos.textoObligatorio("descripcion", formulario.getDescripcion(), 160);
        validarTipoYDuplicado(codigo, tipo, formulario.getId());
        if (formulario.getId() == null) {
            lineas.save(new LineaTransporte(codigo, tipo, descripcion));
        } else {
            linea = obtener(formulario.getId());
            linea.actualizar(codigo, tipo, descripcion);
        }
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        LineaTransporte linea;

        linea = obtener(id);
        if (tramos.existsByLineaTransporteId(id)) {
            throw new DatoIncorrectoException(null, "La línea está asignada a un tramo. Retira ese tramo primero.");
        }
        lineas.delete(linea);
    }

    private void validarTipoYDuplicado(String codigo, String tipo, Long id) {
        boolean duplicado;

        if (!TIPOS.contains(tipo)) {
            throw new DatoIncorrectoException("tipo", "Selecciona un tipo de línea válido.");
        }
        if (id == null) {
            duplicado = lineas.findByCodigoAndTipo(codigo, tipo).isPresent();
        } else {
            duplicado = lineas.existsByCodigoAndTipoAndIdNot(codigo, tipo, id);
        }
        if (duplicado) {
            throw new DatoIncorrectoException("codigo", "Ese código ya existe para el tipo de transporte elegido.");
        }
    }
}
