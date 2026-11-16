package com.example.demo.controller;

import com.example.demo.model.RolUsuario;
import com.example.demo.service.GestionPersonalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

    private final GestionPersonalService gestionPersonalService;

    public AdminUsuarioController(GestionPersonalService gestionPersonalService) {
        this.gestionPersonalService = gestionPersonalService;
    }

    @GetMapping
    public java.util.List<UsuarioResumen> listar() {
        return gestionPersonalService.listarUsuarios();
    }

    @GetMapping("/{usuarioId}/asignaciones")
    public ResponseEntity<?> obtenerAsignaciones(@PathVariable long usuarioId) {
        try {
            return ResponseEntity.ok(gestionPersonalService.obtenerAsignaciones(usuarioId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody CrearUsuarioRequest request) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(gestionPersonalService.crearUsuario(request));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{usuarioId}/rol")
    public ResponseEntity<?> cambiarRol(@PathVariable long usuarioId, @RequestBody Map<String, String> body) {
        try {
            RolUsuario rol = RolUsuario.valueOf(body.getOrDefault("rol", ""));
            gestionPersonalService.cambiarRol(usuarioId, rol);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{usuarioId}/estadios/{estadioId}")
    public ResponseEntity<?> asignarEstadio(@PathVariable long usuarioId, @PathVariable int estadioId) {
        try {
            gestionPersonalService.asignarEstadio(usuarioId, estadioId);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{usuarioId}/estadios/{estadioId}")
    public ResponseEntity<Void> quitarEstadio(@PathVariable long usuarioId, @PathVariable int estadioId) {
        gestionPersonalService.quitarEstadio(usuarioId, estadioId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{usuarioId}/eventos/{eventoId}")
    public ResponseEntity<?> asignarEvento(@PathVariable long usuarioId, @PathVariable int eventoId) {
        try {
            gestionPersonalService.asignarEvento(usuarioId, eventoId);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{usuarioId}/eventos/{eventoId}")
    public ResponseEntity<Void> quitarEvento(@PathVariable long usuarioId, @PathVariable int eventoId) {
        gestionPersonalService.quitarEvento(usuarioId, eventoId);
        return ResponseEntity.noContent().build();
    }
}
