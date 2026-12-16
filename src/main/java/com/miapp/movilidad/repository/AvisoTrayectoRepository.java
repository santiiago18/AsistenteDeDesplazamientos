package com.miapp.movilidad.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.miapp.movilidad.model.AvisoTrayecto;

public interface AvisoTrayectoRepository extends JpaRepository<AvisoTrayecto, Long> {
    boolean existsByIdAndTrayectoUsuarioId(Long id, Long usuarioId);

    @EntityGraph(attributePaths = "trayecto")
    List<AvisoTrayecto> findTop20ByTrayectoUsuarioIdAndLeidoFalseAndFechaObjetivoGreaterThanEqualOrderByActualizadoDesc(
            Long usuarioId, LocalDate desde);
    Optional<AvisoTrayecto> findByTrayectoIdAndFechaObjetivo(Long trayectoId, LocalDate fechaObjetivo);

    @EntityGraph(attributePaths = "trayecto")
    List<AvisoTrayecto> findTop20ByLeidoFalseAndFechaObjetivoGreaterThanEqualOrderByActualizadoDesc(LocalDate desde);

    @Query("select a.trayecto.id from AvisoTrayecto a where a.id = :id")
    Optional<Long> buscarTrayectoId(@Param("id") Long id);

    @Modifying
    @Query("""
            update AvisoTrayecto a set a.leido = true, a.resuelto = true
            where a.trayecto.id = :id and a.fechaObjetivo >= :desde
            """)
    void resolverDesde(@Param("id") Long id, @Param("desde") LocalDate desde);
}
