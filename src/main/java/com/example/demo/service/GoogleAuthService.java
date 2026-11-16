package com.example.demo.service;

import com.example.demo.model.Usuario;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class GoogleAuthService {

    private final UsuarioRepository usuarioRepository;
    private final RestTemplate restTemplate;

    @Value("${app.google.client-id}")
    private String clientId;

    @Value("${app.google.client-secret}")
    private String clientSecret;

    @Value("${app.google.redirect-uri}")
    private String redirectUri;

    public GoogleAuthService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
        this.restTemplate = new RestTemplate();
    }

    /**
     * Intercambia el código de autorización de Google por un token de acceso
     * y obtiene los datos del usuario.
     */
    public Map<String, Object> intercambiarCodigoPorDatos(String code) {
        try {
            // 1. Intercambiar el código por un token de acceso
            String tokenUrl = "https://oauth2.googleapis.com/token";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("code", code);
            params.add("client_id", clientId);
            params.add("client_secret", clientSecret);
            params.add("redirect_uri", redirectUri);
            params.add("grant_type", "authorization_code");

            System.out.println("--> [GoogleAuth] Enviando token request a Google. redirect_uri = " + redirectUri);

            HttpEntity<MultiValueMap<String, String>> tokenRequest = new HttpEntity<>(params, headers);

            ResponseEntity<Map> tokenResponse = restTemplate.exchange(
                    tokenUrl, HttpMethod.POST, tokenRequest, Map.class
            );

            if (tokenResponse.getStatusCode() != HttpStatus.OK || tokenResponse.getBody() == null) {
                throw new RuntimeException("Error al intercambiar el código de Google");
            }

            // Si Google devolvió un id_token, extraemos los datos directamente del payload (sin hacer una segunda llamada de red que pueda fallar por timeout)
            String idToken = (String) tokenResponse.getBody().get("id_token");
            if (idToken != null) {
                try {
                    String[] parts = idToken.split("\\.");
                    if (parts.length >= 2) {
                        byte[] decodedBytes = java.util.Base64.getUrlDecoder().decode(parts[1]);
                        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                        @SuppressWarnings("unchecked")
                        Map<String, Object> claims = mapper.readValue(decodedBytes, Map.class);
                        System.out.println("--> [GoogleAuth] Datos extraídos directamente de id_token para: " + claims.get("email"));
                        return claims;
                    }
                } catch (Exception ex) {
                    System.err.println("--> [GoogleAuth] No se pudo parsear id_token, recurriendo a userinfo: " + ex.getMessage());
                }
            }

            String accessToken = (String) tokenResponse.getBody().get("access_token");

            // 2. Obtener los datos del usuario con el token (fallback)
            String userInfoUrl = "https://www.googleapis.com/oauth2/v2/userinfo";
            HttpHeaders userHeaders = new HttpHeaders();
            userHeaders.setBearerAuth(accessToken);

            HttpEntity<String> userRequest = new HttpEntity<>(userHeaders);
            ResponseEntity<Map> userResponse = restTemplate.exchange(
                    userInfoUrl, HttpMethod.GET, userRequest, Map.class
            );

            if (userResponse.getStatusCode() != HttpStatus.OK || userResponse.getBody() == null) {
                throw new RuntimeException("Error al obtener los datos del usuario de Google");
            }

            return userResponse.getBody();
        } catch (org.springframework.web.client.HttpStatusCodeException ex) {
            System.err.println("--> [GoogleAuth ERROR HTTP " + ex.getStatusCode() + "]: " + ex.getResponseBodyAsString());
            throw new RuntimeException("Google API error: " + ex.getResponseBodyAsString(), ex);
        } catch (Exception ex) {
            System.err.println("--> [GoogleAuth ERROR GENERAL]: " + ex.getMessage());
            ex.printStackTrace();
            throw ex;
        }
    }

    /**
     * Busca o crea un usuario basado en los datos de Google.
     */
    public Usuario buscarOCrearUsuario(Map<String, Object> googleData) {
        String email = (String) googleData.get("email");
        String nombre = (String) googleData.get("given_name");
        String fotoUrl = (String) googleData.get("picture");

        // Buscar por email primero
        Optional<Usuario> existingUser = usuarioRepository.findByEmail(email);
        if (existingUser.isPresent()) {
            Usuario usuario = existingUser.get();
            // Actualizar foto si cambió
            if (fotoUrl != null && !fotoUrl.equals(usuario.getFotoUrl())) {
                usuario.setFotoUrl(fotoUrl);
            }
            return usuarioRepository.save(usuario);
        }

        // Crear nuevo usuario
        // Generar username único basado en email
        String username = email.split("@")[0] + "_" + UUID.randomUUID().toString().substring(0, 8);
        Usuario nuevoUsuario = new Usuario(username, "GOOGLE_OAUTH_USER", "USER");
        nuevoUsuario.setEmail(email);
        nuevoUsuario.setFotoUrl(fotoUrl);

        return usuarioRepository.save(nuevoUsuario);
    }
}
