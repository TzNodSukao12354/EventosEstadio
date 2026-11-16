package com.example.demo.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/boletos_test?createDatabaseIfNotExist=true",
        "spring.sql.init.mode=never"
})
@AutoConfigureMockMvc
class AuthPasswordIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @BeforeEach
    void resetearPasswordAdmin() {
        // Borrar admin y recrearlo con admin123
        usuarioRepository.findByUsername("admin").ifPresent(u -> {
            usuarioRepository.delete(u);
        });
        Usuario admin = new Usuario("admin", passwordEncoder.encode("admin123"), "ADMIN");
        usuarioRepository.save(admin);
    }

    @Test
    void changingPasswordRequiresAuthenticationAndRevokesPreviousJwt() throws Exception {
        mockMvc.perform(put("/auth/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"admin123","newPassword":"NuevaClaveSegura2026",
                                  "confirmPassword":"NuevaClaveSegura2026"}
                                """))
                .andExpect(status().isForbidden());

        String oldToken = login("admin", "admin123");
        mockMvc.perform(put("/auth/password")
                        .header("Authorization", "Bearer " + oldToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"admin123","newPassword":"NuevaClaveSegura2026",
                                 "confirmPassword":"NuevaClaveSegura2026"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/entradas")
                        .header("Authorization", "Bearer " + oldToken))
                .andExpect(status().isForbidden());

        String newToken = login("admin", "NuevaClaveSegura2026");
        assertNotEquals(oldToken, newToken);
        mockMvc.perform(get("/entradas")
                        .header("Authorization", "Bearer " + newToken))
                .andExpect(status().isOk());
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = response.path("token").asText();
        assertNotNull(token);
        return token;
    }
}
