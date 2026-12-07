package com.gamms.demo.controller;

import com.gamms.demo.model.Venta;
import com.gamms.demo.service.VentaService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/reportes")
public class ReporteController {

    private final VentaService ventaService;

    public ReporteController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @GetMapping
    public String reporte(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {

        List<Venta> ventas = ventaService.filtrar(desde, hasta);
        model.addAttribute("ventas", ventas);
        model.addAttribute("cantidadVentas", ventas.size());
        model.addAttribute("totalVendido", ventaService.sumarTotal(ventas));
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);

        // Datos del gráfico: total por día dentro del periodo filtrado
        Map<LocalDate, BigDecimal> porDia = ventaService.totalesPorDia(ventas);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        model.addAttribute("etiquetas", porDia.keySet().stream().map(f -> f.format(fmt)).toList());
        model.addAttribute("valores", new ArrayList<>(porDia.values()));

        model.addAttribute("seccion", "reportes");
        return "reportes/reporte";
    }
}