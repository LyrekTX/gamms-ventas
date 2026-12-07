package com.gamms.demo.service;

import com.gamms.demo.model.ProductoTiendaDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class InventarioTallaService {
    private static final List<String> TALLAS = List.of("S", "M", "L", "XL");
    private final JdbcTemplate jdbc;

    public InventarioTallaService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional
    public void sincronizarStock(int productoId, Map<String, Integer> stocks) {
        int total = 0;
        for (String talla : TALLAS) {
            int cantidad = stocks.getOrDefault(talla, 0);
            if (cantidad < 0) throw new IllegalArgumentException("El stock por talla no puede ser negativo.");
            total += cantidad;
            int updated = jdbc.update("UPDATE dbo.PRODUCTOS_TALLAS SET stock=?, fecha_actualizacion=SYSDATETIME() WHERE id_producto=? AND talla=?", cantidad, productoId, talla);
            if (updated == 0) {
                jdbc.update("INSERT INTO dbo.PRODUCTOS_TALLAS (id_producto, talla, stock) VALUES (?, ?, ?)", productoId, talla, cantidad);
            }
        }
        jdbc.update("UPDATE dbo.PRODUCTOS SET stock=?, fecha_actualizacion=SYSDATETIME() WHERE id_producto=?", total, productoId);
    }

    public Map<Integer, Map<String, Integer>> existenciasPorProducto() {
        return jdbc.query("SELECT id_producto, talla, stock FROM dbo.PRODUCTOS_TALLAS ORDER BY id_producto, talla", rs -> {
            Map<Integer, Map<String, Integer>> existencias = new LinkedHashMap<>();
            while (rs.next()) {
                int id = rs.getInt("id_producto");
                Map<String, Integer> tallas = existencias.computeIfAbsent(id, key -> {
                    Map<String, Integer> inicial = new LinkedHashMap<>();
                    TALLAS.forEach(talla -> inicial.put(talla, 0));
                    return inicial;
                });
                tallas.put(rs.getString("talla"), rs.getInt("stock"));
            }
            return existencias;
        });
    }

    public List<ProductoTiendaDto> catalogo() {
        return jdbc.query("SELECT p.id_producto, p.nombre, p.descripcion, p.precio, p.stock, p.estado, pt.talla, pt.stock AS stock_talla FROM dbo.PRODUCTOS p LEFT JOIN dbo.PRODUCTOS_TALLAS pt ON pt.id_producto=p.id_producto WHERE p.estado=1 ORDER BY p.id_producto, pt.talla",
                rs -> {
                    Map<Integer, CatalogoItem> rows = new LinkedHashMap<>();
                    while (rs.next()) {
                        int id = rs.getInt("id_producto");
                        CatalogoItem p = rows.get(id);
                        if (p == null) {
                            p = new CatalogoItem(id, rs.getString("nombre"), rs.getString("descripcion"),
                                    rs.getBigDecimal("precio"), rs.getInt("stock"));
                            rows.put(id, p);
                        }
                        String talla = rs.getString("talla");
                        if (talla != null) p.tallas.put(talla, rs.getInt("stock_talla"));
                    }
                    return rows.values().stream().map(CatalogoItem::toDto).toList();
                });
    }

    private static final class CatalogoItem {
        private final int id;
        private final String nombre;
        private final String descripcion;
        private final java.math.BigDecimal precio;
        private final int stock;
        private final Map<String, Integer> tallas = new LinkedHashMap<>();

        private CatalogoItem(int id, String nombre, String descripcion, java.math.BigDecimal precio, int stock) {
            this.id = id;
            this.nombre = nombre;
            this.descripcion = descripcion;
            this.precio = precio;
            this.stock = stock;
            TALLAS.forEach(talla -> tallas.put(talla, 0));
        }

        private ProductoTiendaDto toDto() {
            return new ProductoTiendaDto(id, nombre, descripcion, precio, stock, Map.copyOf(tallas));
        }
    }

    @Transactional
    public void descontarSinTalla(long productoId, int cantidad) {
        int restante = cantidad;
        for (String talla : TALLAS) {
            if (restante == 0) break;
            Integer disponible = jdbc.queryForObject("SELECT stock FROM dbo.PRODUCTOS_TALLAS WITH (UPDLOCK, ROWLOCK) WHERE id_producto=? AND talla=?", Integer.class, productoId, talla);
            int tomar = Math.min(disponible == null ? 0 : disponible, restante);
            if (tomar > 0) {
                jdbc.update("UPDATE dbo.PRODUCTOS_TALLAS SET stock=stock-?, fecha_actualizacion=SYSDATETIME() WHERE id_producto=? AND talla=?", tomar, productoId, talla);
                restante -= tomar;
            }
        }
        if (restante > 0) throw new IllegalStateException("Stock insuficiente por tallas para el producto " + productoId + ".");
        jdbc.update("UPDATE dbo.PRODUCTOS SET stock=(SELECT COALESCE(SUM(stock),0) FROM dbo.PRODUCTOS_TALLAS WHERE id_producto=?), fecha_actualizacion=SYSDATETIME() WHERE id_producto=?", productoId, productoId);
    }

    @Transactional
    public void descontarPorTalla(int productoId, String talla, int cantidad) {
        if (!TALLAS.contains(talla) || cantidad < 1) {
            throw new IllegalStateException("Selecciona una talla y cantidad válidas.");
        }
        int actualizados = jdbc.update("UPDATE dbo.PRODUCTOS_TALLAS SET stock=stock-?, fecha_actualizacion=SYSDATETIME() WHERE id_producto=? AND talla=? AND stock>=?",
                cantidad, productoId, talla, cantidad);
        if (actualizados != 1) {
            throw new IllegalStateException("No hay stock suficiente en talla " + talla + ".");
        }
        jdbc.update("UPDATE dbo.PRODUCTOS SET stock=(SELECT COALESCE(SUM(stock),0) FROM dbo.PRODUCTOS_TALLAS WHERE id_producto=?), fecha_actualizacion=SYSDATETIME() WHERE id_producto=?",
                productoId, productoId);
    }
    @Transactional
    public void descontar(List<Map<String, Object>> items) {
        if (items == null || items.isEmpty()) throw new IllegalArgumentException("El carrito está vacío.");
        for (Map<String, Object> item : items) {
            long id = ((Number) item.get("id")).longValue();
            String talla = String.valueOf(item.get("talla")).toUpperCase(Locale.ROOT);
            int cantidad = ((Number) item.get("cantidad")).intValue();
            if (!TALLAS.contains(talla) || cantidad < 1) throw new IllegalArgumentException("Talla o cantidad inválida.");
            int updated = jdbc.update("UPDATE dbo.PRODUCTOS_TALLAS SET stock=stock-?, fecha_actualizacion=SYSDATETIME() WHERE id_producto=? AND talla=? AND stock>=?", cantidad, id, talla, cantidad);
            if (updated != 1) throw new IllegalStateException("Stock insuficiente para el producto " + id + " talla " + talla + ".");
            jdbc.update("UPDATE dbo.PRODUCTOS SET stock=(SELECT COALESCE(SUM(stock),0) FROM dbo.PRODUCTOS_TALLAS WHERE id_producto=?), fecha_actualizacion=SYSDATETIME() WHERE id_producto=?", id, id);
        }
    }
}
