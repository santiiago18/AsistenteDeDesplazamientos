package com.miapp.movilidad.repository;

import com.miapp.movilidad.model.EjecucionMonitoreo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

public interface EjecucionMonitoreoRepository extends JpaRepository<EjecucionMonitoreo, Long> {
    List<EjecucionMonitoreo> findByTrayectoIdOrderByFechaHoraDescIdDesc(Long trayectoId);

    Optional<EjecucionMonitoreo> findFirstByTrayectoIdAndFechaHoraGreaterThanEqualOrderByFechaHoraDescIdDesc(
            Long trayectoId, LocalDateTime desde);

    @Query("""
            select e from EjecucionMonitoreo e join fetch e.trayecto t
            where t.usuario.id = :usuarioId and not exists (
                select actual.id from EjecucionMonitoreo actual
                where actual.trayecto = t and (actual.fechaHora > e.fechaHora
                      or (actual.fechaHora = e.fechaHora and actual.id > e.id))
            )
            """)
    List<EjecucionMonitoreo> buscarUltimasEjecuciones(@org.springframework.data.repository.query.Param("usuarioId") Long usuarioId);
}
