package com.gamms.demo.model;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RequestValidationTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (factory != null) factory.close();
    }

    @Test
    void registroDeCompradorAceptaDatosValidosYRechazaCorreoMalFormado() {
        assertTrue(validator.validate(new CustomerAuthRequest("Elvis Ayala", "elvis@example.com", "ClaveSegura123")).isEmpty());
        assertFalse(validator.validate(new CustomerAuthRequest("Elvis Ayala", "correo-invalido", "ClaveSegura123")).isEmpty());
    }

    @Test
    void checkoutValidaTallaCantidadTelefonoYMetodoDePago() {
        TiendaCheckoutRequest valido = new TiendaCheckoutRequest(
                "web-123", "+51 999 123 456", "DELIVERY", "Av. Ejemplo 123", "Chiclayo", "Portón negro",
                "EFECTIVO", List.of(new TiendaCheckoutRequest.Item(1, "M", 2)));
        assertTrue(validator.validate(valido).isEmpty());

        TiendaCheckoutRequest invalido = new TiendaCheckoutRequest(
                "web-123", "teléfono", "DELIVERY", "Av. Ejemplo 123", "Chiclayo", null,
                "PAGO_DESCONOCIDO", List.of(new TiendaCheckoutRequest.Item(1, "XXL", 0)));
        assertFalse(validator.validate(invalido).isEmpty());
    }
}
