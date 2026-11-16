package com.example.demo.controller;

import com.example.demo.filter.JWTUtil;
import com.example.demo.model.Usuario;
import com.example.demo.service.GoogleAuthService;
import com.example.demo.service.PasswordService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JWTUtil jwtUtil;
    private final PasswordService passwordService;
    private final GoogleAuthService googleAuthService;

    public AuthController(AuthenticationManager authenticationManager, JWTUtil jwtUtil,
                          PasswordService passwordService,
                          GoogleAuthService googleAuthService) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.passwordService = passwordService;
        this.googleAuthService = googleAuthService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Map<String, String> loginRequest) {
        String username = loginRequest.get("username");
        String password = loginRequest.get("password");

        try {
            // 1. Intentar autenticar al usuario con Spring Security
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password)
            );

            // 2. Si la autenticación fue exitosa, obtener el rol
            String role = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .findFirst()
                    .orElse("ROLE_USER");

            // 3. Quitar el prefijo "ROLE_" para el token
            String roleClean = role.replace("ROLE_", "");

            // 4. Generar el token JWT
            long tokenVersion = authentication.getPrincipal() instanceof Usuario usuario
                    ? usuario.getTokenVersion() : 0L;
            String token = jwtUtil.generateToken(username, roleClean, tokenVersion);

            // 5. Devolver el token en la respuesta
            Map<String, String> response = new HashMap<>();
            response.put("token", token);
            response.put("username", username);
            response.put("role", roleClean);

            return ResponseEntity.ok(response);

        } catch (org.springframework.security.core.AuthenticationException e) {
            // Si las credenciales son incorrectas
            Map<String, String> error = new HashMap<>();
            error.put("error", "Credenciales incorrectas o cuenta pendiente de aprobación");
            return ResponseEntity.status(401).body(error);
        }
    }

    @PutMapping("/password")
    public ResponseEntity<Map<String, String>> cambiarPassword(
            @RequestBody CambiarPasswordRequest request,
            Authentication authentication) {
        try {
            passwordService.cambiarPassword(
                    authentication.getName(),
                    request.currentPassword(),
                    request.newPassword(),
                    request.confirmPassword());
            return ResponseEntity.ok(Map.of("message", "Contraseña actualizada. Inicia sesión con la nueva contraseña."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/google/callback")
    public ResponseEntity<Map<String, String>> googleCallback(@RequestParam String code) {
        try {
            // 1. Intercambiar el código por los datos del usuario de Google
            Map<String, Object> googleData = googleAuthService.intercambiarCodigoPorDatos(code);

            // 2. Buscar o crear el usuario en la base de datos
            Usuario usuario = googleAuthService.buscarOCrearUsuario(googleData);

            // 3. Generar un JWT con rol USER
            String token = jwtUtil.generateToken(usuario.getUsername(), usuario.getRol(), usuario.getTokenVersion());

            // 4. Devolver el token y los datos del usuario
            Map<String, String> response = new HashMap<>();
            response.put("token", token);
            response.put("username", usuario.getUsername());
            response.put("role", usuario.getRol());
            response.put("email", usuario.getEmail() != null ? usuario.getEmail() : "");
            response.put("nombre", (String) googleData.getOrDefault("name", usuario.getUsername()));
            response.put("foto_url", usuario.getFotoUrl() != null ? usuario.getFotoUrl() : "");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("--> [AuthController ERROR]: " + e.getMessage());
            e.printStackTrace();
            Map<String, String> error = new HashMap<>();
            error.put("error", "Error al autenticar con Google: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }
}