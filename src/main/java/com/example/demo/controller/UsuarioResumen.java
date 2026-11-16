package com.example.demo.controller;

public record UsuarioResumen(Long id, String username, String rol, boolean enabled, String email, String fotoUrl) {
}
