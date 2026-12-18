package com.miapp.movilidad.repository;
import com.miapp.movilidad.model.VinculoTelegramPendiente;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.Optional;
public interface VinculoTelegramPendienteRepository extends JpaRepository<VinculoTelegramPendiente,Long> {
 Optional<VinculoTelegramPendiente> findByCodigoAndCaducaAfter(String codigo, LocalDateTime ahora);
 void deleteByUsuarioId(Long usuarioId);
}
