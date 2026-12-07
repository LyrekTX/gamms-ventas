package com.gamms.demo.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class AuthInterceptorTest {
    private final AuthInterceptor interceptor = new AuthInterceptor();

    @Test
    void gerentePuedeConsultarReportes() throws Exception {
        MockHttpServletRequest request = authenticated("GERENTE", "/reportes", "GET");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void empleadoNoPuedeAbrirReportes() throws Exception {
        MockHttpServletRequest request = authenticated("EMPLEADO", "/reportes", "GET");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals("/dashboard?sinPermiso=1", response.getRedirectedUrl());
    }

    @Test
    void solicitudSinUsuarioVuelveALaTienda() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/dashboard");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals("/", response.getRedirectedUrl());
    }

    private MockHttpServletRequest authenticated(String role, String path, String method) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.getSession().setAttribute("usuario", "test.user");
        request.getSession().setAttribute("rol", role);
        return request;
    }
}
