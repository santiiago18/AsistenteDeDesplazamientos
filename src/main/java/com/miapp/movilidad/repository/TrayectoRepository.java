package com.miapp.movilidad.repository;

import com.miapp.movilidad.model.Trayecto;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface TrayectoRepository extends JpaRepository<Trayecto, Long> {
    boolean existsByIdAndUsuarioId(Long id, Long usuarioId);

    @EntityGraph(attributePaths = "usuario")
    List<Trayecto> findByUsuarioIdOrderByNombreAsc(Long usuarioId);
    @EntityGraph(attributePaths = "usuario")
    List<Trayecto> findAllByOrderByNombreAsc();

    @EntityGraph(attributePaths = {"usuario", "tramos.lineaTransporte"})
    Optional<Trayecto> findConDetalleById(Long id);

    @Query("""
            select t.id from Trayecto t where t.usuario.id = :usuarioId and t.id <> :trayectoId
            and abs(t.origenLat - :origenLat) <= 0.003 and abs(t.origenLon - :origenLon) <= 0.003
            and abs(t.destinoLat - :destinoLat) <= 0.003 and abs(t.destinoLon - :destinoLon) <= 0.003
            order by t.id
            """)
    List<Long> buscarIdsAlternativos(@Param("usuarioId") Long usuarioId, @Param("trayectoId") Long trayectoId,
                                     @Param("origenLat") Double origenLat, @Param("origenLon") Double origenLon,
                                     @Param("destinoLat") Double destinoLat, @Param("destinoLon") Double destinoLon,
                                     Pageable pagina);

    @Query("select t.id from Trayecto t where t.diasAviso > 0 order by t.id")
    List<Long> buscarIdsConAvisos();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trayecto t where t.id = :id")
    Optional<Trayecto> buscarParaEditar(@Param("id") Long id);
}
