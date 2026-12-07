package com.gamms.demo.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        Object usuario = request.getSession().getAttribute("usuario");
        if (usuario == null) {
            response.sendRedirect("/");
            return false;
        }
        String rol = String.valueOf(request.getSession().getAttribute("rol")).toUpperCase();
        if (!tienePermiso(request, rol)) {
            response.sendRedirect("/dashboard?sinPermiso=1");
            return false;
        }
        return true;
    }

    private boolean tienePermiso(HttpServletRequest request, String rol) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        if (rol.equals("PROPIETARIO")) return true;
        if (rol.equals("ADMINISTRADOR")) {
            if (path.startsWith("/clientes/eliminar/") || path.startsWith("/productos/eliminar/")) return false;
            return true;
        }
        if (path.equals("/logout") && method.equals(HttpMethod.POST.name())) return true;
        if (path.equals("/dashboard") || path.equals("/ventas") || path.startsWith("/ventas/")) return true;
        if (path.equals("/clientes") && method.equals(HttpMethod.GET.name())) return true;
        if (path.equals("/clientes/nuevo") && method.equals(HttpMethod.GET.name())) return true;
        if (path.equals("/clientes/guardar") && method.equals(HttpMethod.POST.name())) return true;
        if (rol.equals("GERENTE")) {
            if (path.startsWith("/reportes")) return true;
            if (path.equals("/productos") && method.equals(HttpMethod.GET.name())) return true;
            if (path.startsWith("/clientes/editar/") && method.equals(HttpMethod.GET.name())) return true;
            if (path.equals("/clientes/guardar") && method.equals(HttpMethod.POST.name())) return true;
        }
        return false;
    }
}
