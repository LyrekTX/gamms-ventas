package com.gamms.demo.repository;

import com.gamms.demo.model.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VentaRepository extends JpaRepository<Venta, Integer> {
    List<Venta> findByFechaVentaGreaterThanEqualAndFechaVentaLessThanOrderByFechaVentaDesc(
            LocalDateTime desde, LocalDateTime hastaExclusivo);
    List<Venta> findAllByOrderByFechaVentaDesc();
    Optional<Venta> findByReferenciaWeb(String referenciaWeb);
    List<Venta> findByCliente_IdOrderByFechaVentaDesc(Integer clienteId);
}
