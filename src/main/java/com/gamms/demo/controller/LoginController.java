package com.gamms.demo.controller;

import com.gamms.demo.model.Usuario;
import com.gamms.demo.repository.UsuarioRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ResponseBody;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.LocalDateTime;

@Controller
public class LoginController {
    private final UsuarioRepository usuarios;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public LoginController(UsuarioRepository usuarios, AuthenticationManager authenticationManager,
                           SecurityContextRepository securityContextRepository) {
        this.usuarios = usuarios;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/")
    public String raiz() { return "redirect:/tienda"; }

    @GetMapping("/tienda")
    public String tienda() { return "forward:/index.html"; }

    @GetMapping("/login")
    public String mostrarLogin() { return "redirect:/"; }

    @PostMapping("/api/auth/login")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> ingresarDesdeTienda(
            @RequestParam String usuario,
            @RequestParam String password,
            HttpSession session,
            HttpServletRequest request,
            HttpServletResponse response) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(usuario.trim(), password));
        } catch (AuthenticationException ex) {
            return ResponseEntity.status(401).body(Map.of(
                    "ok", false,
                    "message", "Usuario o contraseña incorrectos."
            ));
        }
        Usuario cuenta = usuarios.findByUsuarioAndEstadoTrue(usuario.trim()).orElse(null);
        if (cuenta == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "ok", false,
                    "message", "Usuario o contraseña incorrectos."
            ));
        }
        cuenta.setUltimaConexion(LocalDateTime.now());
        usuarios.save(cuenta);
        request.changeSessionId();
        session.removeAttribute("clienteId");
        session.removeAttribute("clienteNombre");
        session.removeAttribute("clienteEmail");
        session.setAttribute("usuario", cuenta.getUsuario());
        session.setAttribute("usuarioId", cuenta.getId());
        session.setAttribute("rol", cuenta.getRol());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return ResponseEntity.ok(Map.of("ok", true, "rol", cuenta.getRol()));
    }

    @PostMapping("/logout")
    public String cerrarSesion(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}

