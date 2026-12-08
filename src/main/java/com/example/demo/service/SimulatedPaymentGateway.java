package com.example.demo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Implementación simulada de PaymentGateway para desarrollo y pruebas.
 * No cobra dinero real; solo simula el flujo de pago.
 *
 * En producción, reemplazar esta implementación por una real (Yape/Culqi, Niubiz, Izipay, etc.)
 * configurando app.payment.provider=YAPE.
 */
@Service
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "SIMULATED", matchIfMissing = true)
public class SimulatedPaymentGateway implements PaymentGateway {

    private static final Logger logger = LoggerFactory.getLogger(SimulatedPaymentGateway.class);

    @Override
    public PaymentResult processPayment(Double monto, String descripcion, String referencia) {
        String transactionId = "SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        logger.info("💳 Pago simulado procesado - Transacción: {}, Monto: S/{}, Descripción: {}, Referencia: {}",
                transactionId, monto, descripcion, referencia);

        return new PaymentResult(
                true,
                "COMPLETED",
                "Pago simulado exitoso. No se cobró dinero real.",
                transactionId
        );
    }

    @Override
    public PaymentResult verifyPayment(String transactionId) {
        if (transactionId == null || !transactionId.startsWith("SIM-")) {
            return new PaymentResult(false, "FAILED", "Transacción no encontrada");
        }

        logger.info("🔍 Verificación de pago simulado - Transacción: {}", transactionId);
        return new PaymentResult(true, "COMPLETED", "Pago simulado verificado", transactionId);
    }

    @Override
    public PaymentResult cancelPayment(String transactionId) {
        if (transactionId == null || !transactionId.startsWith("SIM-")) {
            return new PaymentResult(false, "FAILED", "Transacción no encontrada");
        }

        logger.info("❌ Cancelación de pago simulado - Transacción: {}", transactionId);
        return new PaymentResult(true, "CANCELLED", "Pago simulado cancelado", transactionId);
    }

    @Override
    public String getProviderName() {
        return "SIMULATED";
    }
}
