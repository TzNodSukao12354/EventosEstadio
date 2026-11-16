package com.example.demo.filter;

import com.example.demo.repository.UsuarioRepository;
import com.example.demo.model.Usuario;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
@Component
public class JWTAuthorizationFilter extends OncePerRequestFilter {

    private final JWTUtil jwtUtil;
    private final UsuarioRepository usuarioRepository;

    public JWTAuthorizationFilter(JWTUtil jwtUtil, UsuarioRepository usuarioRepository) {
        this.jwtUtil = jwtUtil;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/auth/") || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        // 1. Leer el header Authorization
        String header = request.getHeader("Authorization");

        // 2. Verificar si existe el token y si empieza con "Bearer "
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.replace("Bearer ", "");
            String username;
            Long tokenVersion;

            try {
                username = jwtUtil.extractUsername(token);
                tokenVersion = jwtUtil.extractTokenVersion(token);
            } catch (JwtException | IllegalArgumentException e) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.getWriter().write("Token invalido o expirado");
                return;
            }

            Usuario usuario = username == null ? null : usuarioRepository.findByUsername(username).orElse(null);
            boolean tokenVigente = tokenVersion != null && usuario != null
                    && usuario.getTokenVersion() == tokenVersion;

            if (!tokenVigente) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.getWriter().write("Token invalido o revocado");
                return;
            }

            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(username, null, usuario.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }

        // 5. Continuar con la cadena de filtros
        chain.doFilter(request, response);
    }
}