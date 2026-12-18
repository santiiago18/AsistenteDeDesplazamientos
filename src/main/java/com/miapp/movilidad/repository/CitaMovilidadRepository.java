package com.miapp.movilidad.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import com.miapp.movilidad.model.CitaMovilidad;
import org.springframework.data.jpa.repository.Modifying;

public interface CitaMovilidadRepository extends JpaRepository<CitaMovilidad, Long> {
    boolean existsByIdAndTrayectoUsuarioId(Long id, Long usuarioId);

    @EntityGraph(attributePaths = {"trayecto", "trayecto.usuario"})
    List<CitaMovilidad> findByTrayectoUsuarioIdAndInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
            Long usuarioId, LocalDateTime desde, LocalDateTime hasta);
    @EntityGraph(attributePaths = {"trayecto", "trayecto.usuario"})
    Optional<CitaMovilidad> findConTrayectoById(Long id);

    @EntityGraph(attributePaths = {"trayecto", "trayecto.usuario"})
    List<CitaMovilidad> findByInicioGreaterThanEqualAndInicioLessThanOrderByInicioAsc(
            LocalDateTime desde, LocalDateTime hasta);

    void deleteByTrayectoUsuarioId(Long usuarioId);
    @Modifying
    @org.springframework.data.jpa.repository.Query("delete from CitaMovilidad c where c.trayecto.usuario.id=:usuarioId")
    void borrarCitasUsuario(@org.springframework.data.repository.query.Param("usuarioId") Long usuarioId);
}
