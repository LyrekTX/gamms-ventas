package com.gamms.demo.repository;

import com.gamms.demo.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByUsuario(String usuario);
    Optional<Usuario> findByUsuarioAndEstadoTrue(String usuario);
    boolean existsByUsuario(String usuario);
}
