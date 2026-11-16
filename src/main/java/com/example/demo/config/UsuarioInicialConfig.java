package com.example.demo.config;

import com.example.demo.model.Usuario;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class UsuarioInicialConfig {

    @Bean
    public ApplicationRunner crearUsuariosDeDemostracion(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            // Eliminar usuarios de prueba obsoletos
            eliminarSiExiste(usuarioRepository, "admin");
            eliminarSiExiste(usuarioRepository, "user");

            // Crear el nuevo Administrador Oficial
            crearSiNoExiste(
                    usuarioRepository,
                    passwordEncoder,
                    "samiremilianorosaleshuanca6@gmail.com",
                    "TzEstadio",
                    "ADMIN"
            );
        };
    }

    private void eliminarSiExiste(UsuarioRepository usuarioRepository, String username) {
        usuarioRepository.findByUsername(username).ifPresent(usuarioRepository::delete);
    }

    private void crearSiNoExiste(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            String username,
            String password,
            String rol) {
        var existing = usuarioRepository.findByUsername(username);
        if (existing.isEmpty()) {
            usuarioRepository.save(new Usuario(username, passwordEncoder.encode(password), rol));
        }
    }
}
