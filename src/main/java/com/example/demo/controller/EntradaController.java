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
    public ResponseEntity<String> comprarEntrada(@RequestBody ComprarEntradaRequest request,
                                                 Authentication authentication) {
        String errorValidacion = validarRequestCompra(request);
        if (errorValidacion != null) {
            return ResponseEntity.badRequest().body(errorValidacion);
        }

        Entrada entrada = new Entrada();
        entrada.setId(0);
        entrada.setEventoId(request.getEventoId());
        entrada.setZonaId(request.getZonaId());
        entrada.setFila(request.getFila() != null ? request.getFila().trim() : null);
        entrada.setColumna(request.getColumna());
        entrada.setNombreUsuario(request.getNombreUsuario().trim());
        entrada.setDocumentoUsuario(request.getDocumentoUsuario().trim());
        entrada.setCorreoElectronico(request.getCorreoElectronico().trim());
        entrada.setCelular(request.getCelular().trim());
        entrada.setTipoEntrega(request.getTipoEntrega() != null && !request.getTipoEntrega().isBlank()
                ? request.getTipoEntrega().trim().toUpperCase() : "E-TICKET");

        String usuario = (authentication != null && authentication.isAuthenticated() && !"anonymousUser".equals(authentication.getName()))
                ? authentication.getName()
                : request.getCorreoElectronico().trim();
        return responder(entradaService.comprarEntrada(entrada, usuario, request.getTokenPago()));
    }

    // Endpoint para comprar múltiples asientos/entradas en una sola operación (lote)
    @PostMapping("/entradas/lote")
    public ResponseEntity<String> comprarEntradasLote(@RequestBody ComprarLoteRequest request,
                                                      Authentication authentication) {
        String errorValidacion = validarDatosComprador(
                request != null ? request.getEventoId() : 0,
                request != null ? request.getNombreUsuario() : null,
                request != null ? request.getDocumentoUsuario() : null,
                request != null ? request.getCorreoElectronico() : null,
                request != null ? request.getCelular() : null,
                request != null ? request.getTipoEntrega() : null
        );
        if (errorValidacion != null) {
            return ResponseEntity.badRequest().body(errorValidacion);
        }

        String usuario = (authentication != null && authentication.isAuthenticated() && !"anonymousUser".equals(authentication.getName()))
                ? authentication.getName()
                : request.getCorreoElectronico().trim();
        String resultado = entradaService.comprarLote(request, usuario);
        if (resultado.startsWith("CONFLICTO:")) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(resultado.replaceFirst("^CONFLICTO:\\s*", "ERROR: "));
        }
        return responder(resultado);
    }

    private String validarRequestCompra(ComprarEntradaRequest request) {
        if (request == null || request.getZonaId() <= 0) {
            return "ERROR: evento o zona inválidos";
        }
        return validarDatosComprador(
                request.getEventoId(),
                request.getNombreUsuario(),
                request.getDocumentoUsuario(),
                request.getCorreoElectronico(),
                request.getCelular(),
                request.getTipoEntrega()
        );
    }

    private String validarDatosComprador(int eventoId, String nombre, String documento,
                                         String correo, String celular, String tipoEntrega) {
        if (eventoId <= 0) {
            return "ERROR: evento inválido";
        }
        if (nombre == null || nombre.trim().length() < 2) {
            return "ERROR: ingresa un nombre completo válido";
        }
        if (documento == null || !documento.trim().matches("^[A-Za-z0-9\\-]{6,20}$")) {
            return "ERROR: ingresa un número de documento válido";
        }
        if (correo == null || !correo.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            return "ERROR: ingresa un correo electrónico válido";
        }
        if (celular == null || !celular.trim().matches("^9\\d{8}$")) {
            return "ERROR: ingresa un celular peruano válido (9 dígitos iniciando con 9)";
        }
        if (tipoEntrega != null && !tipoEntrega.isBlank()) {
            String entrega = tipoEntrega.trim().toUpperCase();
            if (!"E-TICKET".equals(entrega) && !"FISICA".equals(entrega)) {
                return "ERROR: tipo de entrega inválido";
            }
        }
        return null;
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
