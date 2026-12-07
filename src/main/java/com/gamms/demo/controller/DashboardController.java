package com.gamms.demo.controller;

import com.gamms.demo.model.Venta;
import com.gamms.demo.service.ClienteService;
import com.gamms.demo.service.ProductoService;
import com.gamms.demo.service.VentaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import jakarta.servlet.http.HttpSession;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
public class DashboardController {

    private final ProductoService productoService;
    private final ClienteService clienteService;
    private final VentaService ventaService;

    public DashboardController(ProductoService productoService,
                               ClienteService clienteService,
                               VentaService ventaService) {
        this.productoService = productoService;
        this.clienteService = clienteService;
        this.ventaService = ventaService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, HttpSession session,
                            @org.springframework.web.bind.annotation.RequestParam(required = false) String sinPermiso) {
        List<Venta> ventas = ventaService.listar();
        LocalDate hoy = LocalDate.now();
        List<Venta> ventasHoy = ventas.stream().filter(v -> hoy.equals(v.getFecha())).toList();
        String rol = String.valueOf(session.getAttribute("rol"));
        model.addAttribute("totalProductos", productoService.total());
        model.addAttribute("totalClientes", clienteService.total());
        model.addAttribute("totalVentas", ventas.size());
        model.addAttribute("totalVendido", ventaService.sumarTotal(ventas));
        model.addAttribute("ventasHoy", ventasHoy.size());
        model.addAttribute("totalHoy", ventaService.sumarTotal(ventasHoy));
        model.addAttribute("ventasRecientes", ventas.stream().limit(6).toList());
        model.addAttribute("stockBajo", productoService.listar().stream().filter(p -> p.getStock() <= 5).limit(6).toList());
        model.addAttribute("rol", rol);
        model.addAttribute("nombreRol", switch (rol.toUpperCase()) {
            case "PROPIETARIO" -> "Propietario";
            case "ADMINISTRADOR" -> "Administrador";
            case "GERENTE" -> "Gerente";
            default -> "Equipo de tienda";
        });
        model.addAttribute("sinPermiso", sinPermiso != null);
        model.addAttribute("esAdmin", rol.equalsIgnoreCase("PROPIETARIO") || rol.equalsIgnoreCase("ADMINISTRADOR"));
        model.addAttribute("esGerente", rol.equalsIgnoreCase("GERENTE"));

        // Datos del gráfico: últimos 7 días
        Map<LocalDate, BigDecimal> semana = ventaService.ultimosDias(7);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM");
        model.addAttribute("etiquetas", semana.keySet().stream().map(f -> f.format(fmt)).toList());
        model.addAttribute("valores", new ArrayList<>(semana.values()));

        model.addAttribute("seccion", "dashboard");
        return "dashboard";
    }
}
