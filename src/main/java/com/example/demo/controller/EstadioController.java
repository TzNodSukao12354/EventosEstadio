package com.example.demo.controller;

import org.springframework.web.bind.annotation.*;
import com.example.demo.model.Estadio;
import com.example.demo.service.AutorizacionService;
import com.example.demo.service.EstadioService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import java.util.List;

@RestController
public class EstadioController {
    private final EstadioService estadioService;
    private final AutorizacionService autorizacionService;

    public EstadioController(EstadioService estadioService, AutorizacionService autorizacionService) {
        this.estadioService = estadioService;
        this.autorizacionService = autorizacionService;
    }

    // Endpoint para obtener todos los estadios
    @GetMapping("/estadios")
    public List<Estadio> obtenerTodosLosEstadios() {
        return estadioService.todos();
    }

    @GetMapping("/estadios/{id}")
    public ResponseEntity<Estadio> obtenerEstadioPorId(@PathVariable int id) {
        Estadio estadio = estadioService.obtener(id);
        return estadio == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(estadio);
    }

    // Endpoint para agregar un nuevo estadio
    @PostMapping("/estadios")
    public void agregarNuevoEstadio(@RequestBody Estadio estadio) {
        estadioService.agregar(estadio);
    }

    // Endpoint para actualizar un estadio existente
    @PutMapping("/estadios/{id}")
    public void actualizarEstadio(@PathVariable int id, @RequestBody Estadio nuevoEstadio) {
        estadioService.actualizar(id, nuevoEstadio);
    }

    // Endpoint para eliminar un estadio por su ID
    @DeleteMapping("/estadios/{id}")
    public void eliminarEstadio(@PathVariable int id) {
        estadioService.eliminar(id);
    }
}
