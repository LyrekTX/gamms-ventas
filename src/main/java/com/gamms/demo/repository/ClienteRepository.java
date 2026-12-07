package com.gamms.demo.repository;

import com.gamms.demo.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Integer> {
    List<Cliente> findByNombresContainingIgnoreCaseOrDocumentoContaining(String nombres, String documento);
    Optional<Cliente> findFirstByDocumento(String documento);
    Optional<Cliente> findFirstByEmailIgnoreCase(String email);
}
