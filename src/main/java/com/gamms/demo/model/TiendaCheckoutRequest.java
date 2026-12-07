package com.gamms.demo.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TiendaCheckoutRequest(
        @NotBlank @Size(max = 80)
        String referenciaWeb,
        @NotBlank @Size(max = 20) @Pattern(regexp = "[0-9 +()\\-]{7,20}")
        String telefono,
        @NotBlank @Pattern(regexp = "DELIVERY|RETIRO")
        String tipoEntrega,
        @Size(max = 200)
        String direccion,
        @Size(max = 100)
        String distrito,
        @Size(max = 200)
        String referenciaDireccion,
        @NotBlank @Pattern(regexp = "TARJETA_DEMO|EFECTIVO|YAPE_DEMO")
        String metodoPago,
        @NotEmpty @Size(max = 30) List<@NotNull @Valid Item> items
) {
    public record Item(
            @NotNull @Min(1) Integer productoId,
            @NotBlank @Pattern(regexp = "S|M|L|XL") String talla,
            @Min(1) @Max(20) int cantidad
    ) {}
}
