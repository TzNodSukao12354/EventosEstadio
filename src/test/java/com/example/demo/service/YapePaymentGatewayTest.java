package com.example.demo.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class YapePaymentGatewayTest {

    private final YapePaymentGateway gateway = new YapePaymentGateway();

    @Test
    void pagoYapeExitosoConCodigoUnicoDe6Digitos() {
        PaymentGateway.PaymentRequest req = new PaymentGateway.PaymentRequest(
                250.0, "Clásico - Norte", "user@test.com", "YAPE:987654321:482915", "user@test.com", "987654321"
        );
        PaymentGateway.PaymentResult res = gateway.processPayment(req);
        assertTrue(res.isSuccess());
        assertEquals("COMPLETED", res.getStatus());
        assertNotNull(res.getTransactionId());
        assertTrue(res.getTransactionId().startsWith("YAPE-"));
    }

    @Test
    void rechazaMontoSuperiorA500Soles() {
        PaymentGateway.PaymentRequest req = new PaymentGateway.PaymentRequest(
                550.0, "Clásico - Occidente x2", "user@test.com", "YAPE:987654321:482915", "user@test.com", "987654321"
        );
        PaymentGateway.PaymentResult res = gateway.processPayment(req);
        assertFalse(res.isSuccess());
        assertEquals("FAILED", res.getStatus());
        assertTrue(res.getMessage().contains("500"));
    }

    @Test
    void rechazaCodigoDeAprobacionInvalido() {
        PaymentGateway.PaymentRequest req = new PaymentGateway.PaymentRequest(
                100.0, "Clásico", "user@test.com", "YAPE:987654321:123", "user@test.com", "987654321"
        );
        PaymentGateway.PaymentResult res = gateway.processPayment(req);
        assertFalse(res.isSuccess());
    }
}
