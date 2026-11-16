package com.example.demo.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import com.example.demo.model.Entrada;
import com.example.demo.service.AutorizacionService;
import com.example.demo.service.EntradaService;
import com.example.demo.service.QrService;
import java.util.List;
import java.util.Map;

@RestController
public class EntradaController {
    private final EntradaService entradaService;
    private final AutorizacionService autorizacionService;
    private final QrService qrService;

    public EntradaController(EntradaService entradaService, AutorizacionService autorizacionService,
                              QrService qrService) {
        this.entradaService = entradaService;
        this.autorizacionService = autorizacionService;
        this.qrService = qrService;
    }

    // Endpoint para obtener todas las entradas
    @GetMapping("/entradas")
    public List<Entrada> obtenerTodasLasEntradas(Authentication authentication) {
        return entradaService.todos(authentication.getName(), esAdministrador(authentication));
    }

    // Endpoint para obtener una entrada por su ID
    @GetMapping("/entradas/{id}")
    public ResponseEntity<Entrada> obtenerEntradaPorId(@PathVariable int id, Authentication authentication) {
        Entrada entrada = entradaService.obtener(id, authentication.getName(), esAdministrador(authentication));
        return entrada == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(entrada);
    }

    // Endpoint para comprar (crear) una entrada -> valida aforo disponible
    // Accesible para invitados (guest checkout) - no requiere login
    @PostMapping("/entradas")
    public ResponseEntity<String> comprarEntrada(@RequestBody Entrada entrada,
                                                 Authentication authentication) {
        String usuario = (authentication != null && authentication.isAuthenticated() && !"anonymousUser".equals(authentication.getName()))
                ? authentication.getName()
                : (entrada.getCorreoElectronico() != null && !entrada.getCorreoElectronico().isBlank() ? entrada.getCorreoElectronico() : "Invitado");
        return responder(entradaService.comprarEntrada(entrada, usuario));
    }

    // Endpoint para reportar una entrada como perdida
    @PutMapping("/entradas/{id}/reportar-perdida")
    public ResponseEntity<String> reportarEntradaPerdida(@PathVariable int id, Authentication authentication) {
        return responder(entradaService.reportarPerdida(
                id, authentication.getName(), esAdministrador(authentication)));
    }

    // Endpoint para solicitar la reimpresion de una entrada danada
    @PostMapping("/entradas/{id}/reimpresion")
    public ResponseEntity<String> solicitarReimpresionEntrada(@PathVariable int id, Authentication authentication) {
        return responder(entradaService.solicitarReimpresion(
                id, authentication.getName(), esAdministrador(authentication)));
    }

    // Endpoint para validar si, a la hora actual, todavia se puede ingresar
    @GetMapping("/entradas/{id}/validar-ingreso")
    public ResponseEntity<String> validarIngresoEntrada(@PathVariable int id, Authentication authentication) {
        Entrada entrada = entradaService.buscarPorId(id);
        if (entrada == null) {
            return ResponseEntity.notFound().build();
        }
        autorizacionService.exigirValidacionEvento(authentication, entrada.getEventoId());
        return responder(entradaService.validarIngreso(
                id, authentication.getName(), true));
    }

    // Endpoint para marcar una entrada como usada (cuando la persona ya entro al estadio)
    @PutMapping("/entradas/{id}/marcar-usada")
    public ResponseEntity<String> marcarEntradaUsada(@PathVariable int id, Authentication authentication) {
        Entrada entrada = entradaService.buscarPorId(id);
        if (entrada == null) {
            return ResponseEntity.notFound().build();
        }
        autorizacionService.exigirValidacionEvento(authentication, entrada.getEventoId());
        return responder(entradaService.marcarUsada(
                id, authentication.getName(), true));
    }

    // Endpoint para "eliminar" una entrada. No la borra del todo (no seria realista),
    // solo cambia su estado a CANCELADA y libera el cupo de la zona.
    @DeleteMapping("/entradas/{id}")
    public ResponseEntity<String> cancelarEntrada(@PathVariable int id, Authentication authentication) {
        return responder(entradaService.cancelar(
                id, authentication.getName(), esAdministrador(authentication)));
    }

    // Endpoint para obtener la imagen QR de una entrada
    @GetMapping(value = "/entradas/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> obtenerQrEntrada(@PathVariable int id, Authentication authentication) {
        Entrada entrada = entradaService.obtener(id, authentication.getName(), esAdministrador(authentication));
        if (entrada == null) {
            return ResponseEntity.notFound().build();
        }
        if (entrada.getTicketToken() == null || entrada.getTicketToken().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        byte[] qrBytes = qrService.generarQrImagen(entrada.getTicketToken());
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(qrBytes);
    }

    // Endpoint público para validar una entrada por su token QR (usado por el scanner)
    // Requiere autenticación con rol CONTROL_ACCESO o ADMIN (configurado en SecurityConfig)
    @PostMapping("/api/validar-ticket/{token}")
    public ResponseEntity<Map<String, Object>> validarTicketPorToken(@PathVariable String token) {
        Entrada entrada = entradaService.buscarPorTicketToken(token);
        if (entrada == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "exito", false, "mensaje", "ERROR: token de entrada no encontrado"
            ));
        }
        if ("SIMULADO".equals(entrada.getEstadoPago())) {
            return ResponseEntity.ok().body(Map.of(
                    "exito", false, "mensaje", "ADVERTENCIA: esta entrada es una simulación de prueba",
                    "estado", entrada.getEstado(), "estadoPago", entrada.getEstadoPago()
            ));
        }
        if ("USADA".equals(entrada.getEstado())) {
            return ResponseEntity.ok().body(Map.of(
                    "exito", false, "mensaje", "ERROR: esta entrada ya fue usada",
                    "estado", entrada.getEstado()
            ));
        }
        if ("CANCELADA".equals(entrada.getEstado()) || "PERDIDA".equals(entrada.getEstado())) {
            return ResponseEntity.ok().body(Map.of(
                    "exito", false, "mensaje", "ERROR: esta entrada está " + entrada.getEstado(),
                    "estado", entrada.getEstado()
            ));
        }
        return ResponseEntity.ok().body(Map.of(
                "exito", true, "mensaje", "Entrada válida",
                "estado", entrada.getEstado(), "estadoPago", entrada.getEstadoPago(),
                "id", entrada.getId(), "nombreUsuario", entrada.getNombreUsuario(),
                "eventoId", entrada.getEventoId(), "zonaId", entrada.getZonaId()
        ));
    }

    private boolean esAdministrador(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private ResponseEntity<String> responder(String resultado) {
        if (resultado.startsWith("ERROR:")) {
            HttpStatus status = resultado.contains("no existe o no tienes permiso")
                    ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
            return ResponseEntity.status(status).body(resultado);
        }
        return ResponseEntity.ok(resultado);
    }
}
