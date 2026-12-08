package com.example.demo.controller;

import java.util.List;

/**
 * DTO para comprar múltiples asientos/entradas en una sola operación transaccional.
 */
public class ComprarLoteRequest {

    private int eventoId;
    private int zonaId; // Zona por defecto (para zonas generales o si el asiento no especifica zonaId)
    private Integer cantidad; // Usado cuando la zona no requiere asiento numerado
    private List<AsientoSeleccionadoDto> asientos;
    private String nombreUsuario;
    private String documentoUsuario;
    private String correoElectronico;
    private String celular;
    private String tipoEntrega;
    private String tokenPago;

    public static class AsientoSeleccionadoDto {
        private Integer zonaId;
        private String fila;
        private Integer columna;

        public Integer getZonaId() { return zonaId; }
        public void setZonaId(Integer zonaId) { this.zonaId = zonaId; }
        public String getFila() { return fila; }
        public void setFila(String fila) { this.fila = fila; }
        public Integer getColumna() { return columna; }
        public void setColumna(Integer columna) { this.columna = columna; }
    }

    public int getEventoId() { return eventoId; }
    public void setEventoId(int eventoId) { this.eventoId = eventoId; }
    public int getZonaId() { return zonaId; }
    public void setZonaId(int zonaId) { this.zonaId = zonaId; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public List<AsientoSeleccionadoDto> getAsientos() { return asientos; }
    public void setAsientos(List<AsientoSeleccionadoDto> asientos) { this.asientos = asientos; }
    public String getNombreUsuario() { return nombreUsuario; }
    public void setNombreUsuario(String nombreUsuario) { this.nombreUsuario = nombreUsuario; }
    public String getDocumentoUsuario() { return documentoUsuario; }
    public void setDocumentoUsuario(String documentoUsuario) { this.documentoUsuario = documentoUsuario; }
    public String getCorreoElectronico() { return correoElectronico; }
    public void setCorreoElectronico(String correoElectronico) { this.correoElectronico = correoElectronico; }
    public String getCelular() { return celular; }
    public void setCelular(String celular) { this.celular = celular; }
    public String getTipoEntrega() { return tipoEntrega; }
    public void setTipoEntrega(String tipoEntrega) { this.tipoEntrega = tipoEntrega; }
    public String getTokenPago() { return tokenPago; }
    public void setTokenPago(String tokenPago) { this.tokenPago = tokenPago; }
}
