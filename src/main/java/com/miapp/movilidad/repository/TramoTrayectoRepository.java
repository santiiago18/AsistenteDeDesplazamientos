package com.miapp.movilidad.repository;

import com.miapp.movilidad.model.TramoTrayecto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TramoTrayectoRepository extends JpaRepository<TramoTrayecto, Long> {
    Optional<TramoTrayecto> findByIdAndTrayectoId(Long id, Long trayectoId);

    Optional<TramoTrayecto> findByTrayectoIdAndOrden(Long trayectoId, Integer orden);

    boolean existsByLineaTransporteId(Long lineaId);
}
