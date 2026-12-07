package com.gamms.demo.config;

import com.gamms.demo.model.Usuario;
import com.gamms.demo.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class GammsUserDetailsService implements UserDetailsService {
    private final UsuarioRepository usuarios;

    public GammsUserDetailsService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Usuario cuenta = usuarios.findByUsuarioAndEstadoTrue(username.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario o contraseña incorrectos."));
        String rol = cuenta.getRol().trim().toUpperCase(Locale.ROOT);
        return User.withUsername(cuenta.getUsuario())
                .password(cuenta.getPasswordHash())
                .roles(rol)
                .disabled(!Boolean.TRUE.equals(cuenta.getEstado()))
                .build();
    }
}
