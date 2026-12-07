package com.gamms.demo.controller;

import com.gamms.demo.model.DetalleVenta;
import com.gamms.demo.model.Producto;
import com.gamms.demo.model.Venta;
import com.gamms.demo.service.InventarioTallaService;
import com.gamms.demo.service.ProductoService;
import com.gamms.demo.service.VentaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/ventas")
public class VentaController {

    private final ProductoService productoService;
    private final InventarioTallaService inventarioTallas;
    private final VentaService ventaService;

    public VentaController(ProductoService productoService,
                           InventarioTallaService inventarioTallas,
                           VentaService ventaService) {
        this.productoService = productoService;
        this.inventarioTallas = inventarioTallas;
        this.ventaService = ventaService;
    }

    /** Detalles de la venta en curso, guardados en la sesión del usuario. */
    @SuppressWarnings("unchecked")
    private List<DetalleVenta> detalles(HttpSession session) {
        List<DetalleVenta> d = (List<DetalleVenta>) session.getAttribute("detalles");
        if (d == null) {
            d = new ArrayList<>();
            session.setAttribute("detalles", d);
        }
        return d;
    }

    @GetMapping
    public String registro(Model model, HttpSession session) {
        List<DetalleVenta> detalles = detalles(session);
        model.addAttribute("productos", productoService.listar());
        model.addAttribute("existencias", inventarioTallas.existenciasPorProducto());
        model.addAttribute("detalles", detalles);
        model.addAttribute("total", ventaService.totalDetalles(detalles));
        model.addAttribute("historial", ventaService.listar().stream().limit(12).toList());
        model.addAttribute("seccion", "ventas");
        return "ventas/registro";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, Model model, RedirectAttributes ra) {
        Venta venta = ventaService.obtener(id).orElse(null);
        if (venta == null) {
            ra.addFlashAttribute("error", "No encontramos esa venta.");
            return "redirect:/ventas";
        }
        model.addAttribute("venta", venta);
        model.addAttribute("seccion", "ventas");
        return "ventas/detalle";
    }

    @PostMapping("/{id}/estado")
    public String actualizarEstado(@PathVariable Integer id, @RequestParam String estado, RedirectAttributes ra) {
        try {
            ventaService.actualizarEstado(id, estado);
            ra.addFlashAttribute("exito", "Se actualizó el estado del pedido.");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/ventas/" + id;
    }

    @PostMapping("/agregar")
    public String agregar(@RequestParam Integer productoId,
                          @RequestParam String talla,
                          @RequestParam int cantidad,
                          HttpSession session, RedirectAttributes ra) {
        Producto p = productoService.obtener(productoId).orElse(null);
        String tallaSeleccionada = talla == null ? "" : talla.trim().toUpperCase(java.util.Locale.ROOT);
        if (p == null || cantidad <= 0 || !List.of("S", "M", "L", "XL").contains(tallaSeleccionada)) {
            ra.addFlashAttribute("error", "Selecciona un producto, una talla y una cantidad válida.");
            return "redirect:/ventas";
        }
        int disponible = inventarioTallas.existenciasPorProducto()
                .getOrDefault(productoId, java.util.Map.of()).getOrDefault(tallaSeleccionada, 0);
        List<DetalleVenta> detalles = detalles(session);
        // Se combina solo cuando coinciden el producto y la talla.
        DetalleVenta existente = detalles.stream()
                .filter(d -> d.getProducto().getId().equals(productoId) && tallaSeleccionada.equals(d.getTalla()))
                .findFirst().orElse(null);
        int nuevaCantidad = cantidad + (existente != null ? existente.getCantidad() : 0);
        if (nuevaCantidad > disponible) {
            ra.addFlashAttribute("error", "Solo hay " + disponible + " unidades de " + p.getNombre() + " en talla " + tallaSeleccionada + ".");
            return "redirect:/ventas";
        }
        if (existente != null) existente.setCantidad(nuevaCantidad);
        else detalles.add(new DetalleVenta(p, cantidad, tallaSeleccionada));
        return "redirect:/ventas";
    }

    @PostMapping("/quitar/{indice}")
    public String quitar(@PathVariable int indice, HttpSession session) {
        List<DetalleVenta> detalles = detalles(session);
        if (indice >= 0 && indice < detalles.size()) detalles.remove(indice);
        return "redirect:/ventas";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) String documento,
                          @RequestParam(required = false) String email,
                          @RequestParam(required = false) String nombreCliente,
                          HttpSession session, RedirectAttributes ra) {
        List<DetalleVenta> detalles = detalles(session);
        Integer usuarioId = (Integer) session.getAttribute("usuarioId");
        try {
            ventaService.registrar(detalles, documento, email, nombreCliente, usuarioId);
            session.removeAttribute("detalles");
            ra.addFlashAttribute("exito", "Venta registrada correctamente.");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/ventas";
    }
}
