package com.example.demo.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    @Autowired
    private JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean correoHabilitado;

    @Value("${app.mail.from:no-reply@localhost}")
    private String correoRemitente;

    @Value("${app.frontend.url:http://localhost:4200}")
    private String frontendUrl;

    /**
     * Envía un correo de confirmación de compra con el ticketToken y enlace al QR.
     * En modo simulado (app.mail.enabled=false), solo registra un log.
     *
     * @param correoDestino dirección de correo del comprador
     * @param nombreUsuario nombre del comprador
     * @param nombreEvento nombre del evento comprado
     * @param zonaNombre nombre de la zona comprada
     * @param precio precio pagado en soles
     * @param ticketToken UUID único del QR de la entrada
     */
    public void enviarConfirmacionCompra(String correoDestino, String nombreUsuario,
                                         String nombreEvento, String zonaNombre,
                                         Double precio, String ticketToken) {
        if (!correoHabilitado) {
            logger.info("Correo de confirmación simulado para {} - Evento: {}, Zona: {}, Token: {}",
                    correoDestino, nombreEvento, zonaNombre, ticketToken);
            return;
        }

        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(correoRemitente);
            helper.setTo(correoDestino);
            helper.setSubject("✅ Tu entrada para " + nombreEvento);

            String cuerpoHtml = construirCuerpoHtml(nombreUsuario, nombreEvento, zonaNombre,
                    precio, ticketToken);
            helper.setText(cuerpoHtml, true);

            mailSender.send(message);
            logger.info("Correo de confirmación enviado a {} para el evento {}", correoDestino, nombreEvento);
        } catch (MessagingException e) {
            logger.error("Error al enviar correo de confirmación a {}: {}", correoDestino, e.getMessage());
        }
    }

    /**
     * Construye el cuerpo HTML del correo de confirmación de compra.
     * Incluye los datos de la entrada y el ticketToken para que el comprador
     * pueda presentar el QR en la entrada del evento.
     */
    private String construirCuerpoHtml(String nombreUsuario, String nombreEvento,
                                       String zonaNombre, Double precio, String ticketToken) {
        String qrUrl = frontendUrl + "/mis-entradas";

        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "<meta charset='UTF-8'>" +
                "<style>" +
                "body { font-family: Arial, sans-serif; margin: 0; padding: 20px; background-color: #f5f5f5; }" +
                ".container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 8px; overflow: hidden; box-shadow: 0 2px 4px rgba(0,0,0,0.1); }" +
                ".header { background-color: #2c3e50; color: #ffffff; padding: 30px 20px; text-align: center; }" +
                ".header h1 { margin: 0; font-size: 24px; }" +
                ".content { padding: 30px 20px; }" +
                ".content h2 { color: #2c3e50; margin-top: 0; }" +
                ".info-box { background-color: #f8f9fa; border-left: 4px solid #3498db; padding: 15px; margin: 20px 0; }" +
                ".info-box p { margin: 5px 0; }" +
                ".token-box { background-color: #2c3e50; color: #ffffff; padding: 15px; text-align: center; border-radius: 4px; margin: 20px 0; }" +
                ".token-box .label { font-size: 12px; text-transform: uppercase; letter-spacing: 1px; opacity: 0.8; }" +
                ".token-box .value { font-size: 16px; font-family: monospace; word-break: break-all; margin-top: 5px; }" +
                ".price { font-size: 28px; font-weight: bold; color: #27ae60; }" +
                ".footer { background-color: #f8f9fa; padding: 20px; text-align: center; font-size: 12px; color: #7f8c8d; }" +
                ".btn { display: inline-block; padding: 12px 24px; background-color: #3498db; color: #ffffff; text-decoration: none; border-radius: 4px; margin: 10px 0; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                "<div class='container'>" +
                "<div class='header'>" +
                "<h1>🎟️ Confirmación de Compra</h1>" +
                "</div>" +
                "<div class='content'>" +
                "<h2>Hola " + nombreUsuario + ",</h2>" +
                "<p>¡Tu compra fue exitosa! Aquí tienes los detalles de tu entrada:</p>" +
                "<div class='info-box'>" +
                "<p><strong>Evento:</strong> " + nombreEvento + "</p>" +
                "<p><strong>Zona:</strong> " + zonaNombre + "</p>" +
                "<p><strong>Precio:</strong> <span class='price'>S/" + String.format("%.2f", precio) + "</span></p>" +
                "</div>" +
                "<p>Tu código QR único para ingresar al evento:</p>" +
                "<div class='token-box'>" +
                "<div class='label'>Token de entrada</div>" +
                "<div class='value'>" + ticketToken + "</div>" +
                "</div>" +
                "<p>Presenta este código QR en la entrada del evento. También puedes verlo en tu perfil:</p>" +
                "<p style='text-align: center;'><a href='" + qrUrl + "' class='btn'>Ver mis entradas</a></p>" +
                "<p><strong>Importante:</strong></p>" +
                "<ul>" +
                "<li>Guarda este correo o toma captura de tu código QR.</li>" +
                "<li>Cada entrada es única y no transferible.</li>" +
                "<li>Revisa el reglamento del estadio antes del evento.</li>" +
                "</ul>" +
                "</div>" +
                "<div class='footer'>" +
                "<p>Este correo fue enviado automáticamente. Por favor no respondas a este mensaje.</p>" +
                "<p>© 2024 Plataforma de Ticketing</p>" +
                "</div>" +
                "</div>" +
                "</body>" +
                "</html>";
    }
}