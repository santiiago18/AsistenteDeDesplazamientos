package com.miapp.movilidad.repository;

import com.miapp.movilidad.model.LineaTransporte;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface LineaTransporteRepository extends JpaRepository<LineaTransporte, Long> {
    List<LineaTransporte> findAllByOrderByTipoAscCodigoAsc();

    Optional<LineaTransporte> findByCodigoAndTipo(String codigo, String tipo);

    boolean existsByCodigoAndTipoAndIdNot(String codigo, String tipo, Long id);
}
