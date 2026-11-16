package com.example.demo.controller;

import org.springframework.web.bind.annotation.*;
import com.example.demo.model.Zona;
import com.example.demo.model.Evento;
import com.example.demo.service.AutorizacionService;
import com.example.demo.service.ZonaService;
import com.example.demo.service.EventoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import java.util.List;
import java.util.Map;

@RestController
public class ZonaController {
    private final ZonaService zonaService;
    private final EventoService eventoService;
    private final AutorizacionService autorizacionService;

    public ZonaController(ZonaService zonaService, EventoService eventoService,
                          AutorizacionService autorizacionService) {
        this.zonaService = zonaService;
        this.eventoService = eventoService;
        this.autorizacionService = autorizacionService;
    }

    @GetMapping("/eventos/{eventoId}/zonas")
    public ResponseEntity<List<Zona>> obtenerZonasDeEvento(
            @PathVariable int eventoId, Authentication authentication) {
        Evento evento = eventoService.obtener(eventoId);
        if (evento == null) {
            return ResponseEntity.notFound().build();
        }
        if (!autorizacionService.puedeVerEvento(authentication, evento)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "No tienes permiso para consultar este evento");
        }
        return ResponseEntity.ok(zonaService.obtenerParaEvento(evento));
    }

    @PostMapping("/eventos/{eventoId}/zonas")
    public ResponseEntity<?> crearZonaDeEvento(
            @PathVariable int eventoId, @RequestBody Zona zona, Authentication authentication) {
        Evento evento = eventoService.obtener(eventoId);
        if (evento == null) {
            return ResponseEntity.notFound().build();
        }
        autorizacionService.exigirGestionEvento(authentication, eventoId);
        if (zona.getNombre() == null || zona.getNombre().isBlank()
                || zona.getPrecio() < 0 || zona.getAforoMaximo() < 1) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "La zona requiere nombre, precio no negativo y aforo máximo mayor que cero"));
        }
        zona.setId(0);
        zona.setEventoId(eventoId);
        zona.setEstadioId(evento.getEstadioId());
        zona.setAforoActual(0);
        if (zona.getRequiereAsiento() == null) {
            zona.setRequiereAsiento(false);
        }
        zonaService.agregar(zona);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/eventos/{eventoId}/zonas/{zonaId}")
    public ResponseEntity<Void> actualizarZonaDeEvento(
            @PathVariable int eventoId, @PathVariable int zonaId, @RequestBody Zona nuevaZona,
            Authentication authentication) {
        Evento evento = eventoService.obtener(eventoId);
        Zona existente = zonaService.obtener(zonaId);
        if (evento == null || existente == null || !Integer.valueOf(eventoId).equals(existente.getEventoId())) {
            return ResponseEntity.notFound().build();
        }
        autorizacionService.exigirGestionEvento(authentication, eventoId);
        if (nuevaZona.getNombre() == null || nuevaZona.getNombre().isBlank()
                || nuevaZona.getPrecio() < 0 || nuevaZona.getAforoMaximo() < 1) {
            return ResponseEntity.badRequest().build();
        }
        nuevaZona.setEventoId(eventoId);
        nuevaZona.setEstadioId(evento.getEstadioId());
        zonaService.actualizar(zonaId, nuevaZona);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/eventos/{eventoId}/zonas/{zonaId}")
    public ResponseEntity<Void> eliminarZonaDeEvento(
            @PathVariable int eventoId, @PathVariable int zonaId, Authentication authentication) {
        Evento evento = eventoService.obtener(eventoId);
        Zona zona = zonaService.obtener(zonaId);
        if (evento == null || zona == null || !Integer.valueOf(eventoId).equals(zona.getEventoId())) {
            return ResponseEntity.notFound().build();
        }
        autorizacionService.exigirGestionEvento(authentication, eventoId);
        zonaService.eliminar(zonaId);
        return ResponseEntity.noContent().build();
    }

    // Endpoint para obtener todas las zonas
    @GetMapping("/zonas")
    public List<Zona> obtenerTodasLasZonas() {
        return zonaService.zonasPublicasLegadas();
    }

    // Endpoint para obtener una zona por su ID
    @GetMapping("/zonas/{id}")
    public ResponseEntity<Zona> obtenerZonaPorId(@PathVariable int id) {
        Zona zona = zonaService.obtener(id);
        if (zona == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(zona);
    }

    // Endpoint para obtener las zonas de un estadio especifico
    @GetMapping("/estadios/{estadioId}/zonas")
    public List<Zona> obtenerZonasPorEstadio(@PathVariable int estadioId) {
        return zonaService.obtenerPorEstadio(estadioId);
    }

    // Endpoint para agregar una nueva zona
    @PostMapping("/zonas")
    public ResponseEntity<Void> agregarNuevaZona(@RequestBody Zona zona, Authentication authentication) {
        autorizacionService.exigirGestionEstadio(authentication, zona.getEstadioId());
        zona.setId(0);
        zona.setEventoId(null);
        zonaService.agregar(zona);
        return ResponseEntity.noContent().build();
    }

    // Endpoint para actualizar una zona existente
    @PutMapping("/zonas/{id}")
    public ResponseEntity<Void> actualizarZona(
            @PathVariable int id, @RequestBody Zona nuevaZona, Authentication authentication) {
        Zona existente = zonaService.obtener(id);
        if (existente == null) {
            return ResponseEntity.notFound().build();
        }
        if (existente.getEventoId() != null && !autorizacionService.esAdministrador(authentication)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Las zonas de un evento solo las gestiona su organizador");
        }
        autorizacionService.exigirGestionEstadio(authentication, existente.getEstadioId());
        autorizacionService.exigirGestionEstadio(authentication, nuevaZona.getEstadioId());
        zonaService.actualizar(id, nuevaZona);
        return ResponseEntity.noContent().build();
    }

    // Endpoint para eliminar una zona por su ID
    @DeleteMapping("/zonas/{id}")
    public ResponseEntity<Void> eliminarZona(@PathVariable int id, Authentication authentication) {
        Zona existente = zonaService.obtener(id);
        if (existente == null) {
            return ResponseEntity.notFound().build();
        }
        if (existente.getEventoId() != null && !autorizacionService.esAdministrador(authentication)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Las zonas de un evento solo las gestiona su organizador");
        }
        autorizacionService.exigirGestionEstadio(authentication, existente.getEstadioId());
        zonaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
