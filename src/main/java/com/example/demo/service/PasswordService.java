package com.example.demo.service;

import com.example.demo.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordService {

    private static final int MIN_PASSWORD_LENGTH = 12;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public PasswordService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void cambiarPassword(String username, String currentPassword, String newPassword, String confirmPassword) {
        var usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("No se pudo validar la cuenta."));

        if (currentPassword == null || !passwordEncoder.matches(currentPassword, usuario.getPassword())) {
            throw new IllegalArgumentException("La contraseña actual es incorrecta.");
        }
        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("La nueva contraseña debe tener al menos 12 caracteres.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("La confirmación no coincide con la nueva contraseña.");
        }
        if (passwordEncoder.matches(newPassword, usuario.getPassword())) {
            throw new IllegalArgumentException("La nueva contraseña debe ser diferente a la actual.");
        }

        usuario.cambiarPassword(passwordEncoder.encode(newPassword));
        usuarioRepository.save(usuario);
    }
}
