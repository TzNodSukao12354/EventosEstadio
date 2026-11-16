package com.example.demo.controller;

public record CambiarPasswordRequest(
        String currentPassword,
        String newPassword,
        String confirmPassword) {
}
