package com.gamms.demo.controller;

import com.gamms.demo.model.Producto;
import com.gamms.demo.service.ProductoService;
import com.gamms.demo.service.InventarioTallaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/productos")
public class ProductoController {

    private final ProductoService productoService;
    private final InventarioTallaService inventarioTallas;

    public ProductoController(ProductoService productoService, InventarioTallaService inventarioTallas) {
        this.productoService = productoService;
        this.inventarioTallas = inventarioTallas;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model, HttpSession session) {
        model.addAttribute("productos", productoService.buscar(q));
        model.addAttribute("existencias", inventarioTallas.existenciasPorProducto());
        model.addAttribute("q", q);
        model.addAttribute("seccion", "productos");
        String rol = String.valueOf(session.getAttribute("rol"));
        model.addAttribute("puedeEditar", rol.equals("PROPIETARIO") || rol.equals("ADMINISTRADOR"));
        model.addAttribute("puedeEliminar", rol.equals("PROPIETARIO"));
        return "productos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("producto", new Producto());
        model.addAttribute("tallas", java.util.Map.of("S", 0, "M", 0, "L", 0, "XL", 0));
        model.addAttribute("seccion", "productos");
        return "productos/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id, Model model) {
        Producto p = productoService.obtener(id)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        model.addAttribute("producto", p);
        model.addAttribute("tallas", inventarioTallas.existenciasPorProducto().getOrDefault(
                id, java.util.Map.of("S", 0, "M", 0, "L", 0, "XL", 0)));
        model.addAttribute("seccion", "productos");
        return "productos/form";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Producto producto,
                          @RequestParam(defaultValue = "0") int stockS,
                          @RequestParam(defaultValue = "0") int stockM,
                          @RequestParam(defaultValue = "0") int stockL,
                          @RequestParam(defaultValue = "0") int stockXL) {
        java.util.Map<String, Integer> tallas = java.util.Map.of(
                "S", stockS, "M", stockM, "L", stockL, "XL", stockXL);
        productoService.guardar(producto, tallas);
        return "redirect:/productos";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Integer id) {
        productoService.eliminar(id);
        return "redirect:/productos";
    }
}
