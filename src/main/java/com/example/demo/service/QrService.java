package com.example.demo.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.stereotype.Service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Servicio para generar códigos QR a partir del ticketToken de una entrada.
 * El QR contiene únicamente el token UUID, sin datos personales.
 */
@Service
public class QrService {

    private static final int QR_WIDTH = 300;
    private static final int QR_HEIGHT = 300;
    private static final String QR_COLOR = "0,0,0";
    private static final String BG_COLOR = "255,255,255";

    /**
     * Genera una imagen QR en formato PNG a partir del token de la entrada.
     *
     * @param ticketToken el UUID único de la entrada
     * @return bytes de la imagen PNG
     */
    public byte[] generarQrImagen(String ticketToken) {
        if (ticketToken == null || ticketToken.isBlank()) {
            throw new IllegalArgumentException("El ticketToken no puede ser nulo o vacío");
        }

        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.MARGIN, 1);

        try {
            BitMatrix bitMatrix = qrCodeWriter.encode(
                    ticketToken, BarcodeFormat.QR_CODE, QR_WIDTH, QR_HEIGHT, hints
            );
            BufferedImage image = toBufferedImage(bitMatrix);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", outputStream);
            return outputStream.toByteArray();

        } catch (WriterException e) {
            throw new RuntimeException("Error al generar el código QR", e);
        } catch (IOException e) {
            throw new RuntimeException("Error al convertir el código QR a imagen", e);
        }
    }

    private BufferedImage toBufferedImage(BitMatrix matrix) {
        int width = matrix.getWidth();
        int height = matrix.getHeight();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                image.setRGB(x, y, matrix.get(x, y) ? Integer.parseInt(QR_COLOR.replace(",", ""))
                        : Integer.parseInt(BG_COLOR.replace(",", "")));
            }
        }
        return image;
    }
}
