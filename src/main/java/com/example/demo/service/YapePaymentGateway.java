package com.example.demo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.UUID;

/**
 * Pasarela de pago con Yape mediante código de aprobación único de 6 dígitos (estilo Culqi / pasarela peruana).
 *
 * Activar con: app.payment.provider=YAPE
 * Para cobros reales con Culqi configurar: CULQI_SECRET_KEY (o app.yape.culqi-secret-key).
 * Si no se configura llave privada, valida el formato del celular y del código de 6 dígitos en modo sandbox.
 */
@Service
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "YAPE")
public class YapePaymentGateway implements PaymentGateway {

    private static final Logger logger = LoggerFactory.getLogger(YapePaymentGateway.class);
    private static final double LIMITE_YAPE_SOLES = 500.0;

    @Value("${app.yape.culqi-secret-key:}")
    private String culqiSecretKey;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public PaymentResult processPayment(Double monto, String descripcion, String referencia) {
        return new PaymentResult(false, "FAILED", "Se requiere celular Yape y código de aprobación de 6 dígitos");
    }

    @Override
    public PaymentResult processPayment(PaymentRequest request) {
        if (request == null || request.getMonto() == null || request.getMonto() <= 0) {
            return new PaymentResult(false, "FAILED", "Monto de pago inválido");
        }
        if (request.getMonto() > LIMITE_YAPE_SOLES) {
            return new PaymentResult(false, "FAILED",
                    "Yape permite pagos de hasta S/ 500.00 por operación");
        }

        String token = request.getTokenPago() != null ? request.getTokenPago().trim() : "";
        if (token.isBlank()) {
            return new PaymentResult(false, "FAILED",
                    "Ingresa tu celular Yape y el código de aprobación de 6 dígitos");
        }

        // Formato esperado desde frontend: "YAPE:<celular>:<codigo6digitos>" o token directo de pasarela ("tok_...")
        if (token.startsWith("YAPE:")) {
            String[] partes = token.split(":");
            if (partes.length != 3) {
                return new PaymentResult(false, "FAILED", "Formato de código Yape inválido");
            }
            String celularYape = partes[1].trim();
            String codigoAprobacion = partes[2].trim();

            if (!celularYape.matches("^9\\d{8}$")) {
                return new PaymentResult(false, "FAILED", "Celular Yape inválido (debe tener 9 dígitos e iniciar con 9)");
            }
            if (!codigoAprobacion.matches("^\\d{6}$")) {
                return new PaymentResult(false, "FAILED", "El código de aprobación Yape debe tener exactamente 6 dígitos");
            }
            if ("000000".equals(codigoAprobacion)) {
                return new PaymentResult(false, "FAILED", "Código de aprobación Yape vencido o rechazado");
            }
        }

        // Si hay llave privada de Culqi configurada, procesar cargo real en la API de Culqi
        if (culqiSecretKey != null && !culqiSecretKey.isBlank() && token.startsWith("tok_")) {
            return procesarCargoCulqi(request, token);
        }

        // Modo sandbox Yape (sin llave privada real): valida código único de 6 dígitos y aprueba
        String transactionId = "YAPE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        logger.info("📱 Pago Yape aprobado (sandbox) - Transacción: {}, Monto: S/{}, Ref: {}",
                transactionId, request.getMonto(), request.getReferencia());
        return new PaymentResult(true, "COMPLETED", "Pago con Yape aprobado", transactionId);
    }

    private PaymentResult procesarCargoCulqi(PaymentRequest request, String culqiToken) {
        try {
            long montoCentimos = Math.round(request.getMonto() * 100);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(culqiSecretKey.trim());

            Map<String, Object> body = Map.of(
                    "amount", montoCentimos,
                    "currency_code", "PEN",
                    "email", request.getCorreo() != null ? request.getCorreo() : "cliente@ticketbecause.pe",
                    "source_id", culqiToken,
                    "description", request.getDescripcion() != null ? request.getDescripcion() : "Compra TicketBeCause"
            );

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    "https://api.culqi.com/v2/charges",
                    new HttpEntity<>(body, headers),
                    Map.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Object id = response.getBody().get("id");
                String txId = id != null ? id.toString() : "CULQI-" + UUID.randomUUID().toString().substring(0, 8);
                return new PaymentResult(true, "COMPLETED", "Pago con Yape confirmado", txId);
            }
            return new PaymentResult(false, "FAILED", "La pasarela Yape rechazó el cargo");
        } catch (HttpStatusCodeException ex) {
            logger.warn("Error Culqi Yape HTTP {}: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            return new PaymentResult(false, "FAILED", "Pago con Yape rechazado por la pasarela");
        } catch (Exception ex) {
            logger.error("Error de conexión con pasarela Yape: {}", ex.getMessage());
            return new PaymentResult(false, "FAILED", "No se pudo conectar con la pasarela Yape");
        }
    }

    @Override
    public PaymentResult verifyPayment(String transactionId) {
        if (transactionId == null || transactionId.isBlank()) {
            return new PaymentResult(false, "FAILED", "Transacción no encontrada");
        }
        return new PaymentResult(true, "COMPLETED", "Pago Yape verificado", transactionId);
    }

    @Override
    public PaymentResult cancelPayment(String transactionId) {
        if (transactionId == null || transactionId.isBlank()) {
            return new PaymentResult(false, "FAILED", "Transacción no encontrada");
        }
        return new PaymentResult(true, "CANCELLED", "Reembolso Yape registrado", transactionId);
    }

    @Override
    public String getProviderName() {
        return "YAPE";
    }
}
