package com.miapp.movilidad.repository;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.miapp.movilidad.model.VinculoGoogle;

public interface VinculoGoogleRepository extends JpaRepository<VinculoGoogle, String> {
    java.util.Optional<VinculoGoogle> findByUsuarioId(Long usuarioId);
    void deleteByUsuarioId(Long usuarioId);
    List<VinculoGoogle> findTop5ByUsuarioIdIsNotNullAndReautorizarFalseAndProximaLessThanEqualAndVenceAfterOrderByProximaAsc(Instant ahora, Instant vigente);
    long deleteByVenceLessThanEqual(Instant ahora);
}
