package com.gamms.demo.service;

import com.gamms.demo.model.Producto;
import com.gamms.demo.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class ProductoService {
    private final ProductoRepository repository;
    private final InventarioTallaService inventarioTallas;

    public ProductoService(ProductoRepository repository, InventarioTallaService inventarioTallas) {
        this.repository = repository;
        this.inventarioTallas = inventarioTallas;
    }

    @Transactional(readOnly = true)
    public List<Producto> listar() { return repository.findAll(); }

    @Transactional(readOnly = true)
    public List<Producto> buscar(String texto) {
        if (texto == null || texto.isBlank()) return listar();
        return repository.findByNombreContainingIgnoreCase(texto.trim());
    }

    @Transactional(readOnly = true)
    public Optional<Producto> obtener(Integer id) { return repository.findById(id); }

    @Transactional
    public void guardar(Producto producto, java.util.Map<String, Integer> tallas) {
        producto.setStock(tallas.values().stream().mapToInt(Integer::intValue).sum());
        Producto guardado = repository.save(producto);
        inventarioTallas.sincronizarStock(guardado.getId(), tallas);
    }

    @Transactional
    public void eliminar(Integer id) { repository.deleteById(id); }

    @Transactional(readOnly = true)
    public long total() { return repository.count(); }
}
