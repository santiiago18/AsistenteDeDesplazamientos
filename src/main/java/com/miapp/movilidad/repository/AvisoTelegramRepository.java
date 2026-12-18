package com.miapp.movilidad.repository;
import com.miapp.movilidad.model.AvisoTelegram;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
public interface AvisoTelegramRepository extends JpaRepository<AvisoTelegram,Long>{
 @EntityGraph(attributePaths={"cita","cita.trayecto","cita.trayecto.usuario"})
 List<AvisoTelegram> findTop100ByEnviadoFalseAndProgramadoLessThanEqualOrderByProgramadoAsc(LocalDateTime ahora);
 @Modifying @Query("delete from AvisoTelegram a where a.cita.id=:id") void borrarDeCita(@Param("id") Long citaId);
 @Modifying @Query("delete from AvisoTelegram a where a.cita.trayecto.usuario.id=:id") void borrarDelUsuario(@Param("id") Long usuarioId);
}
