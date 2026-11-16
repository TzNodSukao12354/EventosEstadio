package com.example.demo.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test del QrService para verificar la generación de códigos QR.
 */
@ExtendWith(MockitoExtension.class)
class QrServiceTest {

    private final QrService qrService = new QrService();

    @Test
    @DisplayName("Debe generar una imagen QR PNG a partir de un token válido")
    void generarQrImagen_tokenValido() {
        // Arrange
        String token = "test-uuid-12345-67890";

        // Act
        byte[] qrBytes = qrService.generarQrImagen(token);

        // Assert
        assertNotNull(qrBytes);
        assertTrue(qrBytes.length > 0);
        // Verificar que los bytes iniciales son de una imagen PNG (magic number: 89 50 4E 47)
        assertEquals((byte) 0x89, qrBytes[0]);
        assertEquals((byte) 0x50, qrBytes[1]);
        assertEquals((byte) 0x4E, qrBytes[2]);
        assertEquals((byte) 0x47, qrBytes[3]);
    }

    @Test
    @DisplayName("Debe lanzar excepcion si el token es nulo")
    void generarQrImagen_tokenNulo() {
        assertThrows(IllegalArgumentException.class, () -> qrService.generarQrImagen(null));
    }

    @Test
    @DisplayName("Debe lanzar excepcion si el token está vacío")
    void generarQrImagen_tokenVacio() {
        assertThrows(IllegalArgumentException.class, () -> qrService.generarQrImagen(""));
    }

    @Test
    @DisplayName("Debe generar QR diferente para tokens diferentes")
    void generarQrImagen_tokensDiferentes() {
        // Arrange
        String token1 = "uuid-1-abc";
        String token2 = "uuid-2-xyz";

        // Act
        byte[] qr1 = qrService.generarQrImagen(token1);
        byte[] qr2 = qrService.generarQrImagen(token2);

        // Assert: las imágenes no deben ser iguales
        assertFalse(java.util.Arrays.equals(qr1, qr2),
                "Los QR generados para tokens diferentes no deben ser iguales");
    }
}
