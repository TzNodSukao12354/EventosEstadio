package com.example.demo.service;

import com.example.demo.controller.CrearUsuarioRequest;
import com.example.demo.controller.AsignacionesUsuarioResponse;
import com.example.demo.controller.UsuarioResumen;
import com.example.demo.model.AsignacionEstadio;
import com.example.demo.model.AsignacionEvento;
import com.example.demo.model.Estadio;
import com.example.demo.model.Evento;
import com.example.demo.model.RolUsuario;
import com.example.demo.model.Usuario;
import com.example.demo.repository.AsignacionEstadioRepository;
import com.example.demo.repository.AsignacionEventoRepository;
import com.example.demo.repository.EstadioRepository;
import com.example.demo.repository.EventoRepository;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GestionPersonalService {

    private final UsuarioRepository usuarioRepository;
    private final EstadioRepository estadioRepository;
    private final EventoRepository eventoRepository;
    private final AsignacionEstadioRepository asignacionEstadioRepository;
    private final AsignacionEventoRepository asignacionEventoRepository;
    private final PasswordEncoder passwordEncoder;

    public GestionPersonalService(UsuarioRepository usuarioRepository,
                                  EstadioRepository estadioRepository,
                                  EventoRepository eventoRepository,
                                  AsignacionEstadioRepository asignacionEstadioRepository,
                                  AsignacionEventoRepository asignacionEventoRepository,
                                  PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.estadioRepository = estadioRepository;
        this.eventoRepository = eventoRepository;
        this.asignacionEstadioRepository = asignacionEstadioRepository;
        this.asignacionEventoRepository = asignacionEventoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioResumen> listarUsuarios() {
        return usuarioRepository.findAll().stream()
                .map(this::resumen)
                .toList();
    }

    public AsignacionesUsuarioResponse obtenerAsignaciones(long usuarioId) {
        buscarUsuario(usuarioId);
        return new AsignacionesUsuarioResponse(
                asignacionEstadioRepository.findEstadioIdsByUsuarioId(usuarioId),
                asignacionEventoRepository.findEventoIdsByUsuarioId(usuarioId));
    }

    @Transactional
    public UsuarioResumen crearUsuario(CrearUsuarioRequest request) {
        validarCuenta(request);
        if (usuarioRepository.findByUsername(request.username().trim()).isPresent()) {
            throw new IllegalArgumentException("Ese nombre de usuario ya está registrado");
        }

        Usuario usuario = new Usuario(request.username().trim(),
                passwordEncoder.encode(request.password()), request.rol().name());
        usuario = usuarioRepository.save(usuario);
        return resumen(usuario);
    }

    @Transactional
    public void cambiarRol(long usuarioId, RolUsuario rol) {
        if (rol == null || rol == RolUsuario.ADMIN) {
            throw new IllegalArgumentException("El rol solicitado no se puede asignar desde esta operación");
        }
        Usuario usuario = buscarUsuario(usuarioId);
        usuario.cambiarRol(rol);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void asignarEstadio(long usuarioId, int estadioId) {
        Estadio estadio = estadioRepository.findById(estadioId)
                .orElseThrow(() -> new IllegalArgumentException("El estadio no existe"));
        if (!asignacionEstadioRepository.existsByUsuario_IdAndEstadio_Id(usuarioId, estadioId)) {
            Usuario usuario = buscarUsuario(usuarioId);
            asignacionEstadioRepository.save(new AsignacionEstadio(usuario, estadio));
        }
    }

    @Transactional
    public void quitarEstadio(long usuarioId, int estadioId) {
        asignacionEstadioRepository.deleteByUsuario_IdAndEstadio_Id(usuarioId, estadioId);
    }

    @Transactional
    public void asignarEvento(long usuarioId, int eventoId) {
        Evento evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new IllegalArgumentException("El evento no existe"));
        if (!asignacionEventoRepository.existsByUsuario_IdAndEvento_Id(usuarioId, eventoId)) {
            Usuario usuario = buscarUsuario(usuarioId);
            asignacionEventoRepository.save(new AsignacionEvento(usuario, evento));
        }
    }

    @Transactional
    public void quitarEvento(long usuarioId, int eventoId) {
        asignacionEventoRepository.deleteByUsuario_IdAndEvento_Id(usuarioId, eventoId);
    }

    private Usuario buscarUsuario(long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("El usuario no existe"));
    }

    private void validarCuenta(CrearUsuarioRequest request) {
        if (request == null || request.username() == null || request.username().isBlank()
                || request.username().trim().length() > 80) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio y no debe exceder 80 caracteres");
        }
        if (request.password() == null || request.password().length() < 12
                || request.password().length() > 72) {
            throw new IllegalArgumentException("La contraseña debe tener entre 12 y 72 caracteres");
        }
        if (request.rol() == null || request.rol() == RolUsuario.ADMIN) {
            throw new IllegalArgumentException("Solo se pueden crear cuentas USER");
        }
    }

    private UsuarioResumen resumen(Usuario usuario) {
        return new UsuarioResumen(usuario.getId(), usuario.getUsername(), usuario.getRol(),
                usuario.isEnabled(), usuario.getEmail(), usuario.getFotoUrl());
    }
}
