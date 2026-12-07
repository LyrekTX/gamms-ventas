package com.gamms.demo.controller;

import com.gamms.demo.service.InventarioTallaService;
import com.gamms.demo.service.VentaService;
import com.gamms.demo.model.TiendaCheckoutRequest;
import com.gamms.demo.model.Venta;
import com.gamms.demo.model.ProductoTiendaDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpSession;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/store")
public class TiendaApiController {
    private final InventarioTallaService inventario;
    private final VentaService ventas;
    public TiendaApiController(InventarioTallaService inventario, VentaService ventas) { this.inventario = inventario; this.ventas = ventas; }

    @GetMapping("/catalog")
    public List<ProductoTiendaDto> catalogo() { return inventario.catalogo(); }

    @PostMapping("/checkout")
    public Map<String, Object> checkout(@Valid @RequestBody TiendaCheckoutRequest request, HttpSession session) {
        try {
            Integer clienteId = (Integer) session.getAttribute("clienteId");
            if (clienteId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Inicia sesión con tu cuenta de cliente para finalizar la compra.");
            Venta venta = ventas.registrarWeb(request, clienteId);
            return Map.of("ok", true, "idVenta", venta.getId(), "referenciaWeb", venta.getReferenciaWeb(), "total", venta.getTotal());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }
}
