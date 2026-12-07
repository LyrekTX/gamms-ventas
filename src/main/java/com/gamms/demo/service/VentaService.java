package com.gamms.demo.service;

import com.gamms.demo.model.Cliente;
import com.gamms.demo.model.DetalleVenta;
import com.gamms.demo.model.Producto;
import com.gamms.demo.model.Usuario;
import com.gamms.demo.model.Venta;
import com.gamms.demo.model.TiendaCheckoutRequest;
import com.gamms.demo.repository.ClienteRepository;
import com.gamms.demo.repository.ProductoRepository;
import com.gamms.demo.repository.UsuarioRepository;
import com.gamms.demo.repository.VentaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class VentaService {
    private final VentaRepository ventas;
    private final ProductoRepository productos;
    private final ClienteRepository clientes;
    private final UsuarioRepository usuarios;
    private final InventarioTallaService inventarioTallas;

    public VentaService(VentaRepository ventas, ProductoRepository productos,
                        ClienteRepository clientes, UsuarioRepository usuarios,
                        InventarioTallaService inventarioTallas) {
        this.ventas = ventas;
        this.productos = productos;
        this.clientes = clientes;
        this.usuarios = usuarios;
        this.inventarioTallas = inventarioTallas;
    }

    @Transactional
    public Venta registrar(List<DetalleVenta> carrito, String documentoCliente, String emailCliente,
                          String nombreCliente, Integer usuarioId) {
        if (carrito == null || carrito.isEmpty()) {
            throw new IllegalStateException("Agrega al menos un producto a la venta.");
        }
        Usuario usuario = usuarios.findById(usuarioId)
                .orElseThrow(() -> new IllegalStateException("No se encontró el usuario de la sesión."));
        Cliente cliente = resolverCliente(documentoCliente, emailCliente, nombreCliente);

        List<DetalleVenta> detallesPersistibles = new ArrayList<>();
        Map<LineaVentaKey, Integer> cantidadesPorLinea = new LinkedHashMap<>();
        Map<Integer, Integer> cantidadesPorProducto = new LinkedHashMap<>();
        for (DetalleVenta item : carrito) {
            String talla = item.getTalla() == null ? "" : item.getTalla().toUpperCase(java.util.Locale.ROOT);
            if (item.getCantidad() <= 0 || !List.of("S", "M", "L", "XL").contains(talla)) {
                throw new IllegalStateException("Cada producto debe tener una talla válida y una cantidad mayor que cero.");
            }
            cantidadesPorLinea.merge(new LineaVentaKey(item.getProducto().getId(), talla), item.getCantidad(), Integer::sum);
            cantidadesPorProducto.merge(item.getProducto().getId(), item.getCantidad(), Integer::sum);
        }

        Map<Integer, Producto> productosBloqueados = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> entrada : cantidadesPorProducto.entrySet()) {
            Producto producto = productos.buscarParaActualizarStock(entrada.getKey())
                    .orElseThrow(() -> new IllegalStateException("Uno de los productos ya no existe."));
            if (producto.getStock() < entrada.getValue()) {
                throw new IllegalStateException("Stock insuficiente para: " + producto.getNombre());
            }
            producto.setStock(producto.getStock() - entrada.getValue());
            productosBloqueados.put(producto.getId(), producto);
        }

        for (Map.Entry<LineaVentaKey, Integer> entrada : cantidadesPorLinea.entrySet()) {
            LineaVentaKey linea = entrada.getKey();
            inventarioTallas.descontarPorTalla(linea.productoId(), linea.talla(), entrada.getValue());
            Producto producto = productosBloqueados.get(linea.productoId());
            detallesPersistibles.add(new DetalleVenta(producto, entrada.getValue(), linea.talla()));
        }

        return ventas.save(new Venta(usuario, cliente, detallesPersistibles));
    }

    private record LineaVentaKey(Integer productoId, String talla) {}

    @Transactional
    public Venta registrarWeb(TiendaCheckoutRequest request, Integer clienteId) {
        if (request == null || request.items() == null || request.items().isEmpty())
            throw new IllegalStateException("El carrito está vacío.");
        String referencia = request.referenciaWeb() == null || request.referenciaWeb().isBlank()
                ? UUID.randomUUID().toString() : request.referenciaWeb().trim();
        if (referencia.length() > 36) throw new IllegalStateException("Referencia de compra inválida.");
        Venta repetida = ventas.findByReferenciaWeb(referencia).orElse(null);
        if (repetida != null) return repetida;
        String entrega = normalizar(request.tipoEntrega());
        String pago = normalizar(request.metodoPago());
        if (!List.of("DELIVERY", "RETIRO").contains(entrega)) throw new IllegalStateException("Selecciona delivery o recojo en tienda.");
        if (!List.of("TARJETA_DEMO", "EFECTIVO", "YAPE_DEMO").contains(pago)) throw new IllegalStateException("Selecciona un método de pago válido.");
        String telefono = limpiar(request.telefono());
        if (telefono == null || telefono.length() > 20) throw new IllegalStateException("Ingresa un teléfono válido.");
        String direccion = limpiar(request.direccion()), distrito = limpiar(request.distrito());
        if (entrega.equals("DELIVERY") && (direccion == null || distrito == null))
            throw new IllegalStateException("El delivery requiere dirección y distrito.");
        Usuario web = usuarios.findByUsuario("GAMMS_WEB").orElseThrow(() -> new IllegalStateException("Falta inicializar la cuenta interna de ventas web; reinicia la aplicación."));
        Cliente cliente = clientes.findById(clienteId).orElseThrow(() -> new IllegalStateException("Inicia sesión nuevamente para continuar con la compra."));
        cliente.setTelefono(telefono);
        if (direccion != null) cliente.setDireccion(direccion);
        cliente = clientes.save(cliente);

        Map<LineaVentaKey, Integer> cantidades = new LinkedHashMap<>();
        Map<Integer, Integer> totales = new LinkedHashMap<>();
        for (TiendaCheckoutRequest.Item item : request.items()) {
            if (item == null || item.productoId() == null || item.cantidad() < 1) throw new IllegalStateException("Hay un producto o cantidad inválida en el carrito.");
            String talla = normalizar(item.talla());
            if (!List.of("S", "M", "L", "XL").contains(talla)) throw new IllegalStateException("Selecciona una talla válida.");
            cantidades.merge(new LineaVentaKey(item.productoId(), talla), item.cantidad(), Integer::sum);
            totales.merge(item.productoId(), item.cantidad(), Integer::sum);
        }
        Map<Integer, Producto> bloqueados = new LinkedHashMap<>();
        for (var entrada : totales.entrySet()) {
            Producto p = productos.buscarParaActualizarStock(entrada.getKey()).orElseThrow(() -> new IllegalStateException("Uno de los productos ya no está disponible."));
            if (p.getStock() < entrada.getValue()) throw new IllegalStateException("Stock insuficiente para " + p.getNombre() + ". Actualiza el catálogo.");
            bloqueados.put(p.getId(), p);
        }
        List<DetalleVenta> detalles = new ArrayList<>();
        for (var entrada : cantidades.entrySet()) {
            inventarioTallas.descontarPorTalla(entrada.getKey().productoId(), entrada.getKey().talla(), entrada.getValue());
            detalles.add(new DetalleVenta(bloqueados.get(entrada.getKey().productoId()), entrada.getValue(), entrada.getKey().talla()));
        }
        Venta venta = new Venta(web, cliente, detalles);
        venta.setEstado("PENDIENTE");
        venta.setReferenciaWeb(referencia);
        venta.setTipoEntrega(entrega);
        venta.setDireccionEntrega(entrega.equals("DELIVERY") ? direccion : null);
        venta.setDistritoEntrega(entrega.equals("DELIVERY") ? distrito : null);
        venta.setReferenciaEntrega(entrega.equals("DELIVERY") ? limpiar(request.referenciaDireccion()) : null);
        venta.setTelefonoContacto(telefono);
        venta.setMetodoPago(pago);
        BigDecimal envio = entrega.equals("DELIVERY") && venta.getSubtotal().compareTo(new BigDecimal("199")) < 0 ? new BigDecimal("12.00") : BigDecimal.ZERO;
        venta.setCostoEnvio(envio);
        return ventas.save(venta);
    }

    @Transactional
    public Venta actualizarEstado(Integer ventaId, String estado) {
        String nuevo = normalizar(estado);
        if (!List.of("PENDIENTE", "PREPARANDO", "ENVIADO", "COMPLETADA", "CANCELADA", "REGISTRADA").contains(nuevo))
            throw new IllegalStateException("Selecciona un estado válido para la venta.");
        Venta venta = ventas.findById(ventaId).orElseThrow(() -> new IllegalStateException("No encontramos esa venta."));
        if (venta.getReferenciaWeb() == null && List.of("PENDIENTE", "PREPARANDO", "ENVIADO").contains(nuevo))
            throw new IllegalStateException("El seguimiento de entrega está disponible para pedidos web.");
        if ("CANCELADA".equals(venta.getEstado())) throw new IllegalStateException("Una venta cancelada no puede modificarse.");
        if ("CANCELADA".equals(nuevo)) throw new IllegalStateException("Para cancelar, primero coordina la devolución del stock desde inventario.");
        String actual = venta.getEstado();
        boolean permitido = actual.equals(nuevo)
                || ("PENDIENTE".equals(actual) && "PREPARANDO".equals(nuevo))
                || ("REGISTRADA".equals(actual) && venta.getReferenciaWeb() != null && "PREPARANDO".equals(nuevo))
                || ("PREPARANDO".equals(actual) && ("ENVIADO".equals(nuevo)
                    || ("RETIRO".equals(venta.getTipoEntrega()) && "COMPLETADA".equals(nuevo))))
                || ("ENVIADO".equals(actual) && "COMPLETADA".equals(nuevo))
                || ("REGISTRADA".equals(actual) && "COMPLETADA".equals(nuevo));
        if (!permitido) throw new IllegalStateException("Avanza el pedido siguiendo su estado actual.");
        venta.setEstado(nuevo);
        return ventas.save(venta);
    }

    private String normalizar(String valor) { return valor == null ? "" : valor.trim().toUpperCase(java.util.Locale.ROOT); }

    private Cliente resolverCliente(String documentoIngresado, String emailIngresado, String nombreIngresado) {
        String documento = limpiar(documentoIngresado);
        String email = limpiar(emailIngresado);
        String nombre = limpiar(nombreIngresado);
        if (email != null) email = email.toLowerCase(java.util.Locale.ROOT);
        if (documento == null && email == null) {
            if (nombre != null) throw new IllegalStateException("Para asociar un cliente, ingresa su DNI o correo.");
            return null;
        }
        if (email != null && (email.length() > 100 || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            throw new IllegalStateException("Ingresa un correo electrónico válido.");
        }

        Cliente porDocumento = documento == null ? null : clientes.findFirstByDocumento(documento).orElse(null);
        if (porDocumento != null) {
            verificarCorreoLibre(email, porDocumento.getId());
            if (email != null) porDocumento.setEmail(email);
            return porDocumento;
        }

        Cliente porCorreo = email == null ? null : clientes.findFirstByEmailIgnoreCase(email).orElse(null);
        if (porCorreo != null) {
            String documentoExistente = limpiar(porCorreo.getDocumento());
            if (documento != null && documentoExistente != null && !documento.equals(documentoExistente)) {
                throw new IllegalStateException("Ese correo ya está asociado a otro DNI.");
            }
            if (documento != null) porCorreo.setDocumento(documento);
            return porCorreo;
        }

        if (nombre == null) {
            throw new IllegalStateException("No encontramos ese DNI o correo. Escribe el nombre para crear su ficha.");
        }
        if (nombre.length() > 100 || (documento != null && documento.length() > 20)) {
            throw new IllegalStateException("Revisa el nombre o el DNI: excede el máximo permitido.");
        }
        Cliente nuevo = new Cliente();
        nuevo.setNombres(nombre);
        nuevo.setDocumento(documento);
        nuevo.setEmail(email);
        return clientes.save(nuevo);
    }

    private void verificarCorreoLibre(String email, Integer clienteId) {
        if (email == null) return;
        Cliente otro = clientes.findFirstByEmailIgnoreCase(email).orElse(null);
        if (otro != null && !otro.getId().equals(clienteId)) {
            throw new IllegalStateException("Ese correo ya está asociado a otro cliente.");
        }
    }

    private String limpiar(String valor) {
        if (valor == null || valor.isBlank()) return null;
        return valor.trim();
    }

    @Transactional(readOnly = true)
    public List<Venta> listar() { return ventas.findAllByOrderByFechaVentaDesc(); }

    @Transactional(readOnly = true)
    public java.util.Optional<Venta> obtener(Integer id) { return ventas.findById(id); }

    @Transactional(readOnly = true)
    public List<Venta> filtrar(LocalDate desde, LocalDate hasta) {
        return ventas.findAllByOrderByFechaVentaDesc().stream()
                .filter(v -> desde == null || !v.getFecha().isBefore(desde))
                .filter(v -> hasta == null || !v.getFecha().isAfter(hasta))
                .toList();
    }

    public BigDecimal sumarTotal(List<Venta> lista) {
        return lista.stream().map(Venta::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalDetalles(List<DetalleVenta> detalles) {
        return detalles.stream().map(DetalleVenta::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Map<LocalDate, BigDecimal> totalesPorDia(List<Venta> lista) {
        Map<LocalDate, BigDecimal> mapa = new TreeMap<>();
        for (Venta venta : lista) mapa.merge(venta.getFecha(), venta.getTotal(), BigDecimal::add);
        return mapa;
    }

    @Transactional(readOnly = true)
    public Map<LocalDate, BigDecimal> ultimosDias(int dias) {
        LocalDate hoy = LocalDate.now();
        Map<LocalDate, BigDecimal> mapa = new LinkedHashMap<>();
        for (int i = dias - 1; i >= 0; i--) mapa.put(hoy.minusDays(i), BigDecimal.ZERO);
        for (Venta venta : listar()) {
            mapa.computeIfPresent(venta.getFecha(), (fecha, total) -> total.add(venta.getTotal()));
        }
        return mapa;
    }
}
