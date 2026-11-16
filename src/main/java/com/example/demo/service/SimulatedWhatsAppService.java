package com.example.demo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Implementación simulada de WhatsAppService para desarrollo y pruebas.
 * No envía mensajes reales; solo registra en log lo que se enviaría.
 *
 * En producción, reemplazar esta implementación por una real (Twilio, MessageBird, etc.)
 * configurando app.whatsapp.provider=NOMBRE_PROVEEDOR.
 */
@Service
public class SimulatedWhatsAppService implements WhatsAppService {

    private static final Logger logger = LoggerFactory.getLogger(SimulatedWhatsAppService.class);

    @Value("${app.whatsapp.enabled:false}")
    private boolean whatsappHabilitado;

    @Override
    public WhatsAppResult sendTextMessage(String phoneNumber, String message) {
        if (!whatsappHabilitado) {
            logger.info("📱 WhatsApp simulado - Mensaje a {}: {}", phoneNumber, message);
            return new WhatsAppResult(
                    true,
                    "SIMULATED",
                    "Mensaje simulado. WhatsApp no está configurado.",
                    "SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
            );
        }

        logger.info("📱 WhatsApp simulado - Mensaje a {}: {}", phoneNumber, message);
        String messageId = "SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new WhatsAppResult(true, "SENT", "Mensaje simulado enviado", messageId);
    }

    @Override
    public WhatsAppResult sendTicketMessage(String phoneNumber, String ticketToken,
                                            String eventName, String zoneName, Double price) {
        String message = String.format(
                "🎟️ Tu entrada para %s\n" +
                "Zona: %s\n" +
                "Precio: S/%.2f\n" +
                "Token QR: %s\n" +
                "Presenta este token en la entrada del evento.",
                eventName, zoneName, price, ticketToken
        );

        if (!whatsappHabilitado) {
            logger.info("📱 WhatsApp simulado - Ticket a {} - Evento: {}, Zona: {}, Token: {}",
                    phoneNumber, eventName, zoneName, ticketToken);
            return new WhatsAppResult(
                    true,
                    "SIMULATED",
                    "Ticket simulado. WhatsApp no está configurado.",
                    "SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
            );
        }

        logger.info("📱 WhatsApp simulado - Ticket enviado a {} - Evento: {}", phoneNumber, eventName);
        String messageId = "SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new WhatsAppResult(true, "SENT", "Ticket simulado enviado por WhatsApp", messageId);
    }

    @Override
    public String getProviderName() {
        return "SIMULATED";
    }
}
