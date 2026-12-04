package com.miapp.movilidad.repository;

import com.miapp.movilidad.model.Trayecto;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface TrayectoRepository extends JpaRepository<Trayecto, Long> {
    @EntityGraph(attributePaths = "usuario")
    List<Trayecto> findAllByOrderByNombreAsc();

    @EntityGraph(attributePaths = {"usuario", "tramos.lineaTransporte"})
    Optional<Trayecto> findConDetalleById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trayecto t where t.id = :id")
    Optional<Trayecto> buscarParaEditar(@Param("id") Long id);
}
