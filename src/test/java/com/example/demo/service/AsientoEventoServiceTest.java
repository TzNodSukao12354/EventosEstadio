package com.example.demo.service;

import com.example.demo.model.AsientoEvento;
import com.example.demo.model.Zona;
import com.example.demo.repository.AsientoEventoRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.repository.ZonaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/boletos_test?createDatabaseIfNotExist=true",
        "spring.sql.init.mode=never"
})
class AsientoEventoServiceTest {

    @Autowired
    private AsientoEventoService asientoEventoService;

    @Autowired
    private AsientoEventoRepository asientoEventoRepository;

    @Autowired
    private ZonaRepository zonaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PasswordService passwordService;

    @Test
    void creaUsuariosDemoConContrasenasCifradas() {
        var usuario = usuarioRepository.findByUsername("user").orElseThrow();
        var administrador = usuarioRepository.findByUsername("admin").orElseThrow();

        assertEquals("USER", usuario.getRol());
        assertTrue(passwordEncoder.matches("user123", usuario.getPassword()));
        assertEquals("ADMIN", administrador.getRol());
        assertTrue(passwordEncoder.matches("admin123", administrador.getPassword()));
    }

    @Test
    @Transactional
    void cambiaPasswordSoloConLaActualYGuardaHashNuevo() {
        var usuario = usuarioRepository.findByUsername("user").orElseThrow();
        String hashAnterior = usuario.getPassword();

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> passwordService.cambiarPassword("user", "incorrecta", "NuevaClaveSegura2026", "NuevaClaveSegura2026"));
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> passwordService.cambiarPassword("user", "user123", "corta", "corta"));

        passwordService.cambiarPassword("user", "user123", "NuevaClaveSegura2026", "NuevaClaveSegura2026");

        var usuarioActualizado = usuarioRepository.findByUsername("user").orElseThrow();
        org.junit.jupiter.api.Assertions.assertNotEquals(hashAnterior, usuarioActualizado.getPassword());
        assertTrue(passwordEncoder.matches("NuevaClaveSegura2026", usuarioActualizado.getPassword()));
        assertEquals(1, usuarioActualizado.getTokenVersion());
    }

    @Test
    void generaUnaSolaVezCuandoHaySolicitudesConcurrentes() throws Exception {
        Zona zona = zonaRepository.saveAndFlush(new Zona(0, 1, "Prueba concurrencia", 1, 5000, 0));
        CountDownLatch inicio = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);

        try {
            var primeraSolicitud = executor.submit(() -> {
                inicio.await();
                asientoEventoService.generarAsientosParaZona(1, zona.getId());
                return null;
            });
            var segundaSolicitud = executor.submit(() -> {
                inicio.await();
                asientoEventoService.generarAsientosParaZona(1, zona.getId());
                return null;
            });

            inicio.countDown();
            primeraSolicitud.get(15, TimeUnit.SECONDS);
            segundaSolicitud.get(15, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }

        var asientos = asientoEventoRepository.findByEventoIdAndZonaId(1, zona.getId());
        var ubicaciones = new HashSet<String>();
        for (AsientoEvento asiento : asientos) {
            ubicaciones.add(asiento.getFila() + "-" + asiento.getColumna());
        }

        assertEquals(5000, asientos.size());
        assertEquals(5000, ubicaciones.size());
        assertTrue(asientoEventoRepository.existsByEventoIdAndZonaId(1, zona.getId()));
    }
}
