package com.example.demo.service;

/**
 * Interfaz abstracta para una pasarela de pago.
 * Permite cambiar entre modo simulado y un proveedor real (Niubiz, Izipay, MercadoPago, etc.)
 * sin modificar el código de negocio.
 *
 * Para activar un proveedor real, implementar esta interfaz y configurar la propiedad:
 * app.payment.provider=NOMBRE_PROVEEDOR (en lugar de "SIMULATED")
 */
public interface PaymentGateway {

    /**
     * Procesa un pago y devuelve el resultado.
     *
     * @param monto monto a cobrar en soles
     * @param descripcion descripción de la compra (evento, zona, etc.)
     * @param referencia referencia interna de la compra (ID de entrada o token)
     * @return resultado del pago con estado y mensaje
     */
    PaymentResult processPayment(Double monto, String descripcion, String referencia);

    /**
     * Procesa un pago usando un objeto de solicitud completo (soporta token de pago como Yape).
     */
    default PaymentResult processPayment(PaymentRequest request) {
        return processPayment(request.getMonto(), request.getDescripcion(), request.getReferencia());
    }

    /**
     * Solicitud estructurada de pago para pasarelas reales (Yape/Culqi, etc.).
     */
    class PaymentRequest {
        private Double monto;
        private String descripcion;
        private String referencia;
        private String tokenPago;
        private String correo;
        private String celular;

        public PaymentRequest() {
        }

        public PaymentRequest(Double monto, String descripcion, String referencia,
                              String tokenPago, String correo, String celular) {
            this.monto = monto;
            this.descripcion = descripcion;
            this.referencia = referencia;
            this.tokenPago = tokenPago;
            this.correo = correo;
            this.celular = celular;
        }

        public Double getMonto() { return monto; }
        public void setMonto(Double monto) { this.monto = monto; }
        public String getDescripcion() { return descripcion; }
        public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
        public String getReferencia() { return referencia; }
        public void setReferencia(String referencia) { this.referencia = referencia; }
        public String getTokenPago() { return tokenPago; }
        public void setTokenPago(String tokenPago) { this.tokenPago = tokenPago; }
        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
        public String getCelular() { return celular; }
        public void setCelular(String celular) { this.celular = celular; }
    }

    /**
     * Verifica el estado de un pago previamente procesado.
     *
     * @param transactionId identificador de la transacción devuelto por processPayment
     * @return resultado con el estado actual del pago
     */
    PaymentResult verifyPayment(String transactionId);

    /**
     * Cancela un pago y procesa el reembolso si aplica.
     *
     * @param transactionId identificador de la transacción a cancelar
     * @return resultado de la cancelación
     */
    PaymentResult cancelPayment(String transactionId);

    /**
     * Devuelve el nombre del proveedor de pago.
     */
    String getProviderName();

    /**
     * Resultado de una operación de pago.
     */
    class PaymentResult {
        private boolean success;
        private String status; // PENDING, COMPLETED, FAILED, CANCELLED
        private String message;
        private String transactionId;

        public PaymentResult(boolean success, String status, String message) {
            this.success = success;
            this.status = status;
            this.message = message;
        }

        public PaymentResult(boolean success, String status, String message, String transactionId) {
            this.success = success;
            this.status = status;
            this.message = message;
            this.transactionId = transactionId;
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

        public String getTransactionId() {
            return transactionId;
        }

        public void setTransactionId(String transactionId) {
            this.transactionId = transactionId;
        }
    }
}
