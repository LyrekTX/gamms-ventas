package com.gamms.demo.model;

import java.math.BigDecimal;
import java.util.Map;

public record ProductoTiendaDto(
        long id,
        String nombre,
        String descripcion,
        BigDecimal precio,
        int stock,
        Map<String, Integer> tallas
) {}
