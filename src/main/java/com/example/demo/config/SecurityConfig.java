package com.example.demo.config;

import com.example.demo.filter.JWTAuthorizationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JWTAuthorizationFilter jwtAuthorizationFilter;
    private final CorsConfigurationSource corsConfigurationSource;

    public SecurityConfig(JWTAuthorizationFilter jwtAuthorizationFilter, CorsConfigurationSource corsConfigurationSource) {
        this.jwtAuthorizationFilter = jwtAuthorizationFilter;
        this.corsConfigurationSource = corsConfigurationSource;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/auth/google/callback").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/estadios/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/eventos/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/zonas/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/asientos/**").permitAll()

                        .requestMatchers(HttpMethod.GET, "/entradas/*/validar-ingreso")
                        .hasAnyRole("ADMIN", "CONTROL_ACCESO")
                        .requestMatchers(HttpMethod.PUT, "/entradas/*/marcar-usada")
                        .hasAnyRole("ADMIN", "CONTROL_ACCESO")
                        .requestMatchers(HttpMethod.POST, "/api/validar-ticket/**")
                        .hasAnyRole("ADMIN", "CONTROL_ACCESO")
                        .requestMatchers(HttpMethod.GET, "/entradas/*/qr")
                        .hasAnyRole("ADMIN", "USER")
                        .requestMatchers(HttpMethod.POST, "/entradas").permitAll()
                        .requestMatchers(HttpMethod.POST, "/entradas/lote").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/asientos/reservar").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/asientos/liberar").hasRole("ADMIN")

                        // Los cambios de recintos completos y eventos permiten personal autorizado.
                        .requestMatchers(HttpMethod.POST, "/estadios/**").hasAnyRole("ADMIN", "GESTOR_ESTADIO", "ORGANIZADOR")
                        .requestMatchers(HttpMethod.PUT, "/estadios/**").hasAnyRole("ADMIN", "GESTOR_ESTADIO", "ORGANIZADOR")
                        .requestMatchers(HttpMethod.DELETE, "/estadios/**").hasAnyRole("ADMIN", "GESTOR_ESTADIO")

                        .requestMatchers(HttpMethod.POST, "/eventos/**").hasAnyRole("ADMIN", "GESTOR_ESTADIO", "ORGANIZADOR")
                        .requestMatchers(HttpMethod.PUT, "/eventos/**").hasAnyRole("ADMIN", "GESTOR_ESTADIO", "ORGANIZADOR")
                        .requestMatchers(HttpMethod.DELETE, "/eventos/**").hasAnyRole("ADMIN", "GESTOR_ESTADIO", "ORGANIZADOR")

                        .requestMatchers(HttpMethod.POST, "/zonas/**").hasAnyRole("ADMIN", "GESTOR_ESTADIO", "ORGANIZADOR")
                        .requestMatchers(HttpMethod.PUT, "/zonas/**").hasAnyRole("ADMIN", "GESTOR_ESTADIO", "ORGANIZADOR")
                        .requestMatchers(HttpMethod.DELETE, "/zonas/**").hasAnyRole("ADMIN", "GESTOR_ESTADIO", "ORGANIZADOR")

                        // Cualquier otra petición requiere estar autenticado
                        .anyRequest().authenticated()
                )
                // Agregar el filtro JWT ANTES del filtro de autenticación por defecto
                .addFilterBefore(jwtAuthorizationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Exponer el AuthenticationManager como Bean para usarlo en AuthController
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
}