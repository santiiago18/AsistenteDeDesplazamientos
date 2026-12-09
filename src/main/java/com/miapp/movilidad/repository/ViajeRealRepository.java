package com.miapp.movilidad.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.miapp.movilidad.model.ViajeReal;

public interface ViajeRealRepository extends JpaRepository<ViajeReal, Long> {
    Optional<ViajeReal> findFirstByTrayectoIdAndLlegadaIsNullOrderBySalidaDesc(Long trayectoId);

    List<ViajeReal> findTop100ByTrayectoIdAndLlegadaIsNotNullAndSalidaGreaterThanEqualOrderBySalidaDesc(
            Long trayectoId, Instant desde);

    List<ViajeReal> findTop10ByTrayectoIdAndLlegadaIsNotNullOrderBySalidaDesc(Long trayectoId);
}
