package com.miapp.movilidad.repository;

import com.miapp.movilidad.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    java.util.Optional<Usuario> findByGoogleSub(String sub);
    List<Usuario> findAllByOrderByNombreAsc();

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);
}
