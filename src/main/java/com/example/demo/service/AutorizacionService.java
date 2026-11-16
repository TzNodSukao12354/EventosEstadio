package com.example.demo.service;

import com.example.demo.model.Evento;
import com.example.demo.model.RolUsuario;
import com.example.demo.repository.AsignacionEstadioRepository;
import com.example.demo.repository.AsignacionEventoRepository;
import com.example.demo.repository.EventoRepository;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AutorizacionService {

    private final AsignacionEstadioRepository asignacionEstadioRepository;
    private final AsignacionEventoRepository asignacionEventoRepository;
    private final EventoRepository eventoRepository;
    private final UsuarioRepository usuarioRepository;

    public AutorizacionService(AsignacionEstadioRepository asignacionEstadioRepository,
                               AsignacionEventoRepository asignacionEventoRepository,
                               EventoRepository eventoRepository,
                               UsuarioRepository usuarioRepository) {
        this.asignacionEstadioRepository = asignacionEstadioRepository;
        this.asignacionEventoRepository = asignacionEventoRepository;
        this.eventoRepository = eventoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public boolean esAdministrador(Authentication authentication) {
        return tieneRol(authentication, RolUsuario.ADMIN);
    }

    public boolean tieneRol(Authentication authentication, RolUsuario rol) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + rol.name()));
    }

    public List<Integer> estadiosGestionables(Authentication authentication) {
        return asignacionEstadioRepository.findEstadioIdsByUsuarioId(usuarioId(authentication));
    }

    public Long idUsuario(Authentication authentication) {
        return usuarioId(authentication);
    }

    public boolean puedeVerEvento(Authentication authentication, Evento evento) {
        if (esAdministrador(authentication)) {
            return true;
        }
        return true;
    }

    public void exigirGestionEstadio(Authentication authentication, int estadioId) {
        if (esAdministrador(authentication)) {
            return;
        }
        throw new AccessDeniedException("Solo el administrador puede gestionar estadios");
    }

    public void exigirGestionEvento(Authentication authentication, int eventoId) {
        if (esAdministrador(authentication)) {
            return;
        }
        throw new AccessDeniedException("Solo el administrador puede gestionar eventos");
    }

    public void exigirValidacionEvento(Authentication authentication, int eventoId) {
        if (esAdministrador(authentication)) {
            return;
        }
        throw new AccessDeniedException("Solo el administrador puede validar eventos");
    }

    private Long usuarioId(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new AccessDeniedException("No se pudo identificar al usuario autenticado");
        }
        return usuarioRepository.findByUsername(authentication.getName())
                .map(usuario -> usuario.getId())
                .orElseThrow(() -> new AccessDeniedException("No se pudo identificar al usuario autenticado"));
    }
}
