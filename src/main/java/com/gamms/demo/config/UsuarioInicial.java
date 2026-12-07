package com.gamms.demo.config;

import com.gamms.demo.model.Usuario;
import com.gamms.demo.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class UsuarioInicial {
    @Bean
    ApplicationRunner crearPropietarioInicial(
            UsuarioRepository usuarios,
            PasswordEncoder encoder,
            @Value("${app.bootstrap.username:}") String nombre,
            @Value("${app.bootstrap.password:}") String clave) {
        return args -> {
            if (!usuarios.existsByUsuario("GAMMS_WEB")) {
                Usuario web = new Usuario();
                web.setUsuario("GAMMS_WEB");
                web.setPasswordHash(encoder.encode(java.util.UUID.randomUUID().toString()));
                web.setRol("VENDEDOR");
                web.setEstado(false);
                usuarios.save(web);
            }
            if (nombre.isBlank() || clave.isBlank()) return;
            if (!usuarios.existsByUsuario(nombre)) {
                Usuario usuario = new Usuario();
                usuario.setUsuario(nombre);
                usuario.setPasswordHash(encoder.encode(clave));
                usuario.setRol("PROPIETARIO");
                usuario.setEstado(true);
                usuarios.save(usuario);
            }
        };
    }
}
