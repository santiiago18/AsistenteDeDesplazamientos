package com.miapp.movilidad.repository;
import com.miapp.movilidad.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface UsuarioTelegramRepository extends JpaRepository<Usuario,Long> { Optional<Usuario> findByTelegramChatId(Long chatId); }
