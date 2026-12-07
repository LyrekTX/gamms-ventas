package com.gamms.demo.service;

import com.gamms.demo.model.Cliente;
import com.gamms.demo.repository.ClienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class ClienteService {
    private final ClienteRepository repository;

    public ClienteService(ClienteRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public List<Cliente> listar() { return repository.findAll(); }

    @Transactional(readOnly = true)
    public List<Cliente> buscar(String texto) {
        if (texto == null || texto.isBlank()) return listar();
        String q = texto.trim();
        return repository.findByNombresContainingIgnoreCaseOrDocumentoContaining(q, q);
    }

    @Transactional(readOnly = true)
    public Optional<Cliente> obtener(Integer id) { return repository.findById(id); }

    @Transactional
    public void guardar(Cliente cliente) { repository.save(cliente); }

    @Transactional
    public void eliminar(Integer id) { repository.deleteById(id); }

    @Transactional(readOnly = true)
    public long total() { return repository.count(); }
}
