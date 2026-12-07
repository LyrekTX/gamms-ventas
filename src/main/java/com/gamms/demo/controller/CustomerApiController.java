package com.gamms.demo.controller;

import com.gamms.demo.model.Cliente;
import com.gamms.demo.model.CustomerAuthRequest;
import com.gamms.demo.model.DetalleVenta;
import com.gamms.demo.model.Venta;
import com.gamms.demo.repository.ClienteRepository;
import com.gamms.demo.repository.VentaRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/customer")
public class CustomerApiController {
    private final ClienteRepository clientes;
    private final VentaRepository ventas;
    private final PasswordEncoder passwordEncoder;

    public CustomerApiController(ClienteRepository clientes, VentaRepository ventas, PasswordEncoder passwordEncoder) {
        this.clientes = clientes;
        this.ventas = ventas;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    public ResponseEntity<?> registrar(@Valid @RequestBody CustomerAuthRequest request, HttpSession session,
                                       HttpServletRequest servletRequest) {
        String nombre = limpiar(request.nombre());
        String email = normalizarEmail(request.email());
        String password = request.password();
        if (nombre == null || nombre.length() > 100 || email == null || email.length() > 100
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || password == null || password.length() < 8 || password.length() > 72) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "message", "Revisa tu nombre, correo y contraseña (de 8 a 72 caracteres)."));
        }

        Cliente cliente = clientes.findFirstByEmailIgnoreCase(email).orElse(null);
        if (cliente != null) {
            if (cliente.getPasswordHash() != null && !cliente.getPasswordHash().isBlank()) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("ok", false, "message", "Ya existe una cuenta con ese correo. Inicia sesión."));
            }
            if (!cliente.getNombres().trim().equalsIgnoreCase(nombre)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("ok", false, "message", "Ese correo ya figura en una ficha de cliente. Contacta a la tienda para vincularla."));
            }
            cliente.setPasswordHash(passwordEncoder.encode(password));
        } else {
            cliente = new Cliente();
            cliente.setNombres(nombre);
            cliente.setEmail(email);
            cliente.setPasswordHash(passwordEncoder.encode(password));
        }
        cliente = clientes.save(cliente);
        servletRequest.changeSessionId();
        iniciarSesionCliente(session, cliente);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("ok", true, "id", cliente.getId(), "nombre", cliente.getNombres(), "email", cliente.getEmail()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> ingresar(@Valid @RequestBody CustomerAuthRequest request, HttpSession session,
                                      HttpServletRequest servletRequest) {
        String email = normalizarEmail(request.email());
        String password = request.password();
        Cliente cliente = email == null ? null : clientes.findFirstByEmailIgnoreCase(email).orElse(null);
        if (cliente == null || cliente.getPasswordHash() == null || password == null
                || !passwordEncoder.matches(password, cliente.getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("ok", false, "message", "Correo o contraseña incorrectos."));
        }
        servletRequest.changeSessionId();
        iniciarSesionCliente(session, cliente);
        return ResponseEntity.ok(Map.of("ok", true, "id", cliente.getId(), "nombre", cliente.getNombres(), "email", cliente.getEmail()));
    }

    @GetMapping("/me")
    public ResponseEntity<?> sesion(HttpSession session) {
        Cliente cliente = clienteSesion(session);
        if (cliente == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("ok", false));
        return ResponseEntity.ok(Map.of("ok", true, "id", cliente.getId(), "nombre", cliente.getNombres(), "email", cliente.getEmail()));
    }

    @GetMapping("/orders")
    public ResponseEntity<?> pedidos(HttpSession session) {
        Cliente cliente = clienteSesion(session);
        if (cliente == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("ok", false, "message", "Inicia sesión para ver tus pedidos."));
        List<Map<String, Object>> rows = ventas.findByCliente_IdOrderByFechaVentaDesc(cliente.getId()).stream().map(this::pedidoDto).toList();
        return ResponseEntity.ok(rows);
    }

    @PostMapping("/logout")
    public Map<String, Object> salir(HttpSession session) {
        session.removeAttribute("clienteId");
        session.removeAttribute("clienteNombre");
        session.removeAttribute("clienteEmail");
        return Map.of("ok", true);
    }

    private void iniciarSesionCliente(HttpSession session, Cliente cliente) {
        SecurityContextHolder.clearContext();
        session.removeAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        session.removeAttribute("usuario");
        session.removeAttribute("usuarioId");
        session.removeAttribute("rol");
        session.setAttribute("clienteId", cliente.getId());
        session.setAttribute("clienteNombre", cliente.getNombres());
        session.setAttribute("clienteEmail", cliente.getEmail());
    }

    private Cliente clienteSesion(HttpSession session) {
        Integer id = (Integer) session.getAttribute("clienteId");
        return id == null ? null : clientes.findById(id).orElse(null);
    }

    private Map<String, Object> pedidoDto(Venta venta) {
        Map<String, Object> result = new LinkedHashMap<>();
        String fulfilment = "DELIVERY".equals(venta.getTipoEntrega()) ? "delivery" : "pickup";
        String payment = "TARJETA_DEMO".equals(venta.getMetodoPago()) ? "card" : ("YAPE_DEMO".equals(venta.getMetodoPago()) ? "yape" : "cash");
        String paymentLabel = "TARJETA_DEMO".equals(venta.getMetodoPago()) ? "Tarjeta (demostración)" : ("YAPE_DEMO".equals(venta.getMetodoPago()) ? "Yape (demostración)" : "Efectivo");
        result.put("id", "GAM-" + venta.getId());
        result.put("email", venta.getCliente() == null ? "" : venta.getCliente().getEmail());
        result.put("total", venta.getTotal());
        result.put("subtotal", venta.getSubtotal());
        result.put("shipping", venta.getCostoEnvio());
        result.put("date", venta.getFechaVenta().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        result.put("estado", venta.getEstado());
        result.put("phone", venta.getTelefonoContacto() == null ? "" : venta.getTelefonoContacto());
        result.put("fulfillment", fulfilment);
        result.put("address", venta.getDireccionEntrega() == null ? "" : venta.getDireccionEntrega());
        result.put("district", venta.getDistritoEntrega() == null ? "" : venta.getDistritoEntrega());
        result.put("reference", venta.getReferenciaEntrega() == null ? "" : venta.getReferenciaEntrega());
        result.put("payment", payment);
        result.put("paymentLabel", paymentLabel);
        result.put("items", venta.getDetalles().stream().map(this::itemDto).toList());
        return result;
    }

    private Map<String, Object> itemDto(DetalleVenta detalle) {
        return Map.of("name", detalle.getProducto().getNombre(), "size", detalle.getTalla() == null ? "—" : detalle.getTalla(),
                "qty", detalle.getCantidad(), "price", detalle.getPrecio());
    }

    private String normalizarEmail(String value) { return value == null ? null : value.trim().toLowerCase(Locale.ROOT); }
    private String limpiar(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
