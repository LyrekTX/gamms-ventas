package com.gamms.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Configuration
public class SecurityConfig {

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SecurityFilterChain gammsSecurity(HttpSecurity http, SecurityContextRepository contextRepository) throws Exception {
        CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookiePath("/");
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName("_csrf");

        http.securityContext(context -> context.securityContextRepository(contextRepository))
                .csrf(csrf -> csrf.csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(csrfHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/tienda", "/index.html", "/login", "/api/auth/login",
                                "/api/customer/**", "/api/store/**", "/css/**", "/js/**", "/img/**",
                                "/favicon.ico", "/error").permitAll()
                        .requestMatchers("/clientes/eliminar/**", "/productos/eliminar/**").hasRole("PROPIETARIO")
                        .requestMatchers(HttpMethod.POST, "/productos/guardar", "/productos/nuevo", "/productos/editar/**")
                                .hasAnyRole("PROPIETARIO", "ADMINISTRADOR")
                        .requestMatchers(HttpMethod.GET, "/productos/nuevo", "/productos/editar/**")
                                .hasAnyRole("PROPIETARIO", "ADMINISTRADOR")
                        .requestMatchers("/productos", "/reportes/**")
                                .hasAnyRole("PROPIETARIO", "ADMINISTRADOR", "GERENTE")
                        .requestMatchers("/dashboard", "/ventas/**", "/clientes/**")
                                .hasAnyRole("PROPIETARIO", "ADMINISTRADOR", "GERENTE", "EMPLEADO")
                        .anyRequest().permitAll())
                .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, exception) -> {
                    if (request.getRequestURI().startsWith("/api/")) {
                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                    } else {
                        response.sendRedirect("/");
                    }
                }))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable());

        // Resolve the deferred token on every page so the static store can read the XSRF-TOKEN cookie.
        http.addFilterAfter(new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                            FilterChain filterChain) throws ServletException, IOException {
                CsrfToken token = (CsrfToken) request.getAttribute("_csrf");
                if (token != null) token.getToken();
                filterChain.doFilter(request, response);
            }
        }, CsrfFilter.class);

        return http.build();
    }
}
