package com.example.demo.controller;

import org.springframework.web.bind.annotation.*;
import com.example.demo.model.Entrada;
import com.example.demo.model.Evento;
import com.example.demo.model.Zona;
import com.example.demo.service.AutorizacionService;
import com.example.demo.service.EntradaService;
import com.example.demo.service.EventoService;
import com.example.demo.service.ZonaService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
public class EventoController {
    private final EventoService eventoService;
    private final ZonaService zonaService;
    private final AutorizacionService autorizacionService;

    private final EntradaService entradaService;

    public EventoController(EventoService eventoService, ZonaService zonaService,
                            AutorizacionService autorizacionService, EntradaService entradaService) {
        this.eventoService = eventoService;
        this.zonaService = zonaService;
        this.autorizacionService = autorizacionService;
        this.entradaService = entradaService;
    }

    @GetMapping("/eventos")
    public List<Evento> obtenerEventos(
            @RequestParam(required = false) String fase, Authentication authentication) {
        List<Evento> eventos;
        if (autorizacionService.esAdministrador(authentication)) {
            eventos = eventoService.todos();
        } else {
            eventos = eventoService.publicos();
        }
        return fase == null ? eventos : eventos.stream().filter(evento -> fase.equals(evento.getFase())).toList();
    }

    @GetMapping("/eventos/{id}")
    public ResponseEntity<Evento> obtenerEventoPorId(@PathVariable int id, Authentication authentication) {
        Evento evento = eventoService.obtener(id);
        if (evento == null) {
            return ResponseEntity.notFound().build();
        }
        if (!autorizacionService.puedeVerEvento(authentication, evento)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "No tienes permiso para consultar este evento");
        }
        return ResponseEntity.ok(evento);
    }

    @PostMapping("/eventos")
    public ResponseEntity<?> agregarNuevoEvento(@RequestBody Evento evento, Authentication authentication) {
        try {
            autorizacionService.exigirGestionEstadio(authentication, evento.getEstadioId());
            evento.setId(0);
            evento.setOrganizadorId(null);
            evento.setEstadoPublicacion("PUBLICADO");
            eventoService.agregar(evento);
            return ResponseEntity.ok(evento);
        } catch (org.springframework.security.access.AccessDeniedException ex) {
            throw ex;
        } catch (Exception ex) {
            System.err.println("Error al agregar evento: " + ex.getMessage());
            ex.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @PutMapping("/eventos/{id}")
    public ResponseEntity<Void> actualizarEvento(
            @PathVariable int id, @RequestBody Evento nuevoEvento, Authentication authentication) {
        Evento existente = eventoService.obtener(id);
        if (existente == null) {
            return ResponseEntity.notFound().build();
        }
        autorizacionService.exigirGestionEvento(authentication, id);
        autorizacionService.exigirGestionEstadio(authentication, nuevoEvento.getEstadioId());
        eventoService.actualizar(id, nuevoEvento);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/eventos/{id}")
    public ResponseEntity<Void> eliminarEvento(@PathVariable int id, Authentication authentication) {
        Evento existente = eventoService.obtener(id);
        if (existente == null) {
            return ResponseEntity.notFound().build();
        }
        autorizacionService.exigirGestionEvento(authentication, id);
        eventoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/eventos/{id}/publicar")
    public ResponseEntity<Void> publicarEvento(@PathVariable int id, Authentication authentication) {
        Evento evento = eventoService.obtener(id);
        if (evento == null) {
            return ResponseEntity.notFound().build();
        }
        autorizacionService.exigirGestionEvento(authentication, id);
        if (zonaService.obtenerParaEvento(evento).isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        eventoService.publicar(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Reporte de ventas por evento y zona.
     * Solo accesible por ADMIN, ORGANIZADOR del evento o GESTOR_ESTADIO.
     * Devuelve: total entradas, por zona, por estado, por estadoPago, ingresos estimados.
     */
    @GetMapping("/eventos/{id}/reporte-ventas")
    public ResponseEntity<Map<String, Object>> reporteVentas(@PathVariable int id, Authentication authentication) {
        Evento evento = eventoService.obtener(id);
        if (evento == null) {
            return ResponseEntity.notFound().build();
        }
        autorizacionService.exigirGestionEvento(authentication, id);

        List<Entrada> entradas = entradaService.todos(authentication.getName(), true)
                .stream()
                .filter(e -> e.getEventoId() == id)
                .collect(Collectors.toList());

        // Resumen por zona
        List<Map<String, Object>> resumenZona = zonaService.obtenerParaEvento(evento)
                .stream()
                .map(zona -> {
                    List<Entrada> entradasZona = entradas.stream()
                            .filter(e -> e.getZonaId() == zona.getId())
                            .collect(Collectors.toList());
                    Map<String, Object> zonaMap = new HashMap<>();
                    zonaMap.put("zonaId", zona.getId());
                    zonaMap.put("zonaNombre", zona.getNombre());
                    zonaMap.put("totalEntradas", entradasZona.size());
                    zonaMap.put("vigentes", entradasZona.stream().filter(e -> "VIGENTE".equals(e.getEstado())).count());
                    zonaMap.put("usadas", entradasZona.stream().filter(e -> "USADA".equals(e.getEstado())).count());
                    zonaMap.put("canceladas", entradasZona.stream().filter(e -> "CANCELADA".equals(e.getEstado())).count());
                    zonaMap.put("simuladas", entradasZona.stream().filter(e -> "SIMULADO".equals(e.getEstadoPago())).count());
                    double ingreso = entradasZona.stream()
                            .filter(e -> !"SIMULADO".equals(e.getEstadoPago()) && e.getPrecioPagado() != null)
                            .mapToDouble(Entrada::getPrecioPagado).sum();
                    zonaMap.put("ingresoEstimado", Math.round(ingreso * 100.0) / 100.0);
                    return zonaMap;
                })
                .collect(Collectors.toList());

        // Resumen general
        Map<String, Object> reporte = new HashMap<>();
        reporte.put("eventoId", evento.getId());
        reporte.put("nombreEvento", evento.getNombreEvento());
        reporte.put("totalEntradas", entradas.size());
        reporte.put("vigentes", entradas.stream().filter(e -> "VIGENTE".equals(e.getEstado())).count());
        reporte.put("usadas", entradas.stream().filter(e -> "USADA".equals(e.getEstado())).count());
        reporte.put("canceladas", entradas.stream().filter(e -> "CANCELADA".equals(e.getEstado())).count());
        reporte.put("simuladas", entradas.stream().filter(e -> "SIMULADO".equals(e.getEstadoPago())).count());
        double ingresoTotal = entradas.stream()
                .filter(e -> !"SIMULADO".equals(e.getEstadoPago()) && e.getPrecioPagado() != null)
                .mapToDouble(Entrada::getPrecioPagado).sum();
        reporte.put("ingresoEstimado", Math.round(ingresoTotal * 100.0) / 100.0);
        reporte.put("porZona", resumenZona);

        return ResponseEntity.ok(reporte);
    }
}