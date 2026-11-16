package com.example.demo.service;

/**
 * Interfaz abstracta para envío de mensajes por WhatsApp.
 * Permite cambiar entre modo simulado y un proveedor real (Twilio, MessageBird, etc.)
 * sin modificar el código de negocio.
 *
 * Para activar un proveedor real, implementar esta interfaz y configurar la propiedad:
 * app.whatsapp.provider=NOMBRE_PROVEEDOR (en lugar de "SIMULATED")
 */
public interface WhatsAppService {

    /**
     * Envía un mensaje de texto a un número de WhatsApp.
     *
     * @param phoneNumber número de teléfono con código de país (ej: 51912345678)
     * @param message contenido del mensaje
     * @return resultado del envío
     */
    WhatsAppResult sendTextMessage(String phoneNumber, String message);

    /**
     * Envía un mensaje con el ticket QR a un número de WhatsApp.
     *
     * @param phoneNumber número de teléfono con código de país
     * @param ticketToken token QR de la entrada
     * @param eventName nombre del evento
     * @param zoneName nombre de la zona
     * @param price precio pagado
     * @return resultado del envío
     */
    WhatsAppResult sendTicketMessage(String phoneNumber, String ticketToken,
                                     String eventName, String zoneName, Double price);

    /**
     * Devuelve el nombre del proveedor de WhatsApp.
     */
    String getProviderName();

    /**
     * Resultado de una operación de WhatsApp.
     */
    class WhatsAppResult {
        private boolean success;
        private String status; // SENT, DELIVERED, FAILED
        private String message;
        private String messageId;

        public WhatsAppResult(boolean success, String status, String message) {
            this.success = success;
            this.status = status;
            this.message = message;
        }

        public WhatsAppResult(boolean success, String status, String message, String messageId) {
            this.success = success;
            this.status = status;
            this.message = message;
            this.messageId = messageId;
        }

        public boolean isSuccess() {
            return success;
        }

        public void setSuccess(boolean success) {
            this.success = success;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public String getMessageId() {
            return messageId;
        }

        public void setMessageId(String messageId) {
            this.messageId = messageId;
        }
    }
}
