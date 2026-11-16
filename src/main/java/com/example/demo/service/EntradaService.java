package com.example.demo.service;

import com.example.demo.model.Entrada;
import com.example.demo.model.Estadio;
import com.example.demo.model.Evento;
import com.example.demo.repository.EntradaRepository;
import com.example.demo.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class EntradaService {

    private static final Logger logger = LoggerFactory.getLogger(EntradaService.class);

    private final EntradaRepository entradaRepository;
    private final ZonaService zonaService;
    private final AsientoEventoService asientoEventoService;
    private final EventoService eventoService;
    private final EstadioService estadioService;
    private final EmailService emailService;
    private final PaymentGateway paymentGateway;
    private final WhatsAppService whatsappService;
    private final UsuarioRepository usuarioRepository;

    @Value("${app.payment.mode:SIMULATED}")
    private String modoPago;

    @Value("${app.whatsapp.enabled:false}")
    private boolean whatsappHabilitado;

    // 1. UN SOLO constructor con TODOS los parámetros
    @Autowired
    public EntradaService(EntradaRepository entradaRepository, ZonaService zonaService,
                          AsientoEventoService asientoEventoService,
                          EventoService eventoService, EstadioService estadioService,
                          EmailService emailService, PaymentGateway paymentGateway,
                          WhatsAppService whatsappService,
                          UsuarioRepository usuarioRepository) {
        this.entradaRepository = entradaRepository;
        this.zonaService = zonaService;
        this.asientoEventoService = asientoEventoService;
        this.eventoService = eventoService;
        this.estadioService = estadioService;
        this.emailService = emailService;
        this.paymentGateway = paymentGateway;
        this.whatsappService = whatsappService;
        this.usuarioRepository = usuarioRepository;
    }

    public List<Entrada> todos(String usuarioPropietario, boolean administrador) {
        if (administrador) {
            return entradaRepository.findAll();
        }
        String email = usuarioRepository.findByUsername(usuarioPropietario)
                .map(u -> u.getEmail() != null ? u.getEmail() : usuarioPropietario)
                .orElse(usuarioPropietario);
        return entradaRepository.findByUsuarioPropietarioOrCorreoElectronico(usuarioPropietario, email);
    }

    public Entrada obtener(int id, String usuarioPropietario, boolean administrador) {
        Optional<Entrada> entrada = entradaRepository.findById(id);
        String email = usuarioRepository.findByUsername(usuarioPropietario)
                .map(u -> u.getEmail() != null ? u.getEmail() : usuarioPropietario)
                .orElse(usuarioPropietario);
        return entrada.filter(item -> administrador
                || usuarioPropietario.equals(item.getUsuarioPropietario())
                || (email != null && email.equalsIgnoreCase(item.getCorreoElectronico()))).orElse(null);
    }

    public Entrada buscarPorId(int id) {
        return entradaRepository.findById(id).orElse(null);
    }

    /**
     * Busca una entrada por su ticketToken (UUID del QR).
     * Este método se usa para validación por escaneo de QR sin exponer el ID interno.
     */
    public Entrada buscarPorTicketToken(String ticketToken) {
        return entradaRepository.findByTicketToken(ticketToken);
    }

    // =========================================================================
    // REGLA DE NEGOCIO 1: Comprar entrada con validación de fecha y aforo
    // =========================================================================
    @Transactional // <--- ¡IMPORTANTE! Va AQUÍ, en el método real
    public String comprarEntrada(Entrada entrada, String usuarioPropietario) {
        // Verificar que el modo de pago está habilitado
        if (!"SIMULATED".equalsIgnoreCase(modoPago) && !"REAL".equalsIgnoreCase(modoPago)) {
            return "ERROR: las compras están deshabilitadas hasta configurar una pasarela de pago";
        }

        // 1. Verificar que el evento existe
        Evento evento = eventoService.obtener(entrada.getEventoId());
        if (evento == null) {
            logger.warn("Intento de compra fallido: evento {} no existe", entrada.getEventoId());
            return "ERROR: el evento no existe";
        }
        // 2. VALIDACIÓN DE TIEMPO: Verificar que el evento no haya pasado
        try {
            LocalDateTime fechaEvento = LocalDateTime.parse(evento.getFecha() + "T" + evento.getHora());
            LocalDateTime ahora = LocalDateTime.now();

            if (ahora.isAfter(fechaEvento)) {
                logger.warn("Intento de compra bloqueado: evento {} ya pasó", entrada.getEventoId());
                return "ERROR: el evento ya pasó. No se pueden comprar entradas";
            }
        } catch (Exception e) {
            logger.error("Error al validar fecha del evento {}: {}", entrada.getEventoId(), e.getMessage());
            return "ERROR: formato de fecha/hora inválido";
        }

        if (!"PUBLICADO".equals(evento.getEstadoPublicacion())
                && !(evento.getEstadoPublicacion() == null && evento.getOrganizadorId() == null)) {
            return "ERROR: el evento todavía no está publicado";
        }
        if (!zonaService.perteneceAlEvento(evento, entrada.getZonaId())) {
            return "ERROR: la zona no pertenece a este evento";
        }
        boolean requiereAsiento = zonaService.requiereAsiento(evento, entrada.getZonaId());
        if (requiereAsiento && (entrada.getFila() == null || entrada.getFila().isBlank()
                || entrada.getColumna() == null || entrada.getColumna() < 1)) {
            return "ERROR: debes seleccionar un asiento válido";
        }

        if (requiereAsiento) {
            String reserva = asientoEventoService.reservarAsiento(
                    entrada.getEventoId(), entrada.getZonaId(), entrada.getFila(),
                    entrada.getColumna(), entrada.getDocumentoUsuario());
            if (reserva.startsWith("ERROR:")) {
                return reserva;
            }
        } else {
            entrada.setFila(null);
            entrada.setColumna(null);
        }

        if (!zonaService.ocuparCupoSiDisponible(entrada.getEventoId(), entrada.getZonaId())) {
            if (requiereAsiento) {
                asientoEventoService.liberarAsiento(entrada.getEventoId(), entrada.getZonaId(),
                        entrada.getFila(), entrada.getColumna());
            }
            logger.warn("Intento de compra bloqueado: zona {} llena para evento {}", entrada.getZonaId(), entrada.getEventoId());
            return "ERROR: la zona ya no tiene aforo disponible para este evento";
        }

        // Procesar el pago a través de la pasarela
        Double precio = zonaService.obtener(entrada.getZonaId()).getPrecio();
        String zonaNombre = zonaService.obtener(entrada.getZonaId()).getNombre();
        String descripcion = evento.getNombreEvento() + " - " + zonaNombre;

        PaymentGateway.PaymentResult pagoResult = paymentGateway.processPayment(
                precio, descripcion, usuarioPropietario);

        if (!pagoResult.isSuccess()) {
            // Si el pago falla, liberar los recursos reservados
            if (requiereAsiento) {
                asientoEventoService.liberarAsiento(entrada.getEventoId(), entrada.getZonaId(),
                        entrada.getFila(), entrada.getColumna());
            }
            zonaService.liberarAsiento(entrada.getEventoId(), entrada.getZonaId());
            logger.warn("Pago fallido para evento {} zona {}: {}", entrada.getEventoId(), entrada.getZonaId(), pagoResult.getMessage());
            return "ERROR: " + pagoResult.getMessage();
        }

        // La reserva, la entrada y el aforo comparten esta transacción.
        entrada.setUsuarioPropietario(usuarioPropietario);
        entrada.setEstado("VIGENTE");

        // Determinar el estado del pago según el modo
        if ("SIMULATED".equalsIgnoreCase(modoPago)) {
            entrada.setEstadoPago("SIMULADO");
        } else {
            entrada.setEstadoPago(pagoResult.getStatus());
        }

        entrada.setPrecioPagado(precio);
        entrada.setTicketToken(UUID.randomUUID().toString());
        Entrada entradaGuardada = entradaRepository.save(entrada);

        // LOG: Registrar la compra exitosa
        logger.info("✅ Entrada comprada exitosamente - Evento: {}, Zona: {}, Usuario: {}, Documento: {}, Pago: {}",
                entrada.getEventoId(), entrada.getZonaId(), entrada.getNombreUsuario(),
                entrada.getDocumentoUsuario(), pagoResult.getTransactionId());

        // Envía correo de confirmación con el ticketToken y enlace al QR.
        // En modo simulado (app.mail.enabled=false), solo registra un log.
        if (entrada.getCorreoElectronico() != null && !entrada.getCorreoElectronico().isBlank()) {
            emailService.enviarConfirmacionCompra(
                    entrada.getCorreoElectronico(),
                    entrada.getNombreUsuario(),
                    evento.getNombreEvento(),
                    zonaNombre,
                    entradaGuardada.getPrecioPagado(),
                    entradaGuardada.getTicketToken()
            );
        }

        // Enviar ticket por WhatsApp si está habilitado y hay número de celular
        if (whatsappHabilitado && entrada.getCelular() != null && !entrada.getCelular().isBlank()) {
            // Agregar código de país de Perú (51) si no está presente
            String numero = entrada.getCelular();
            if (!numero.startsWith("51")) {
                numero = "51" + numero;
            }
            whatsappService.sendTicketMessage(
                    numero,
                    entradaGuardada.getTicketToken(),
                    evento.getNombreEvento(),
                    zonaNombre,
                    entradaGuardada.getPrecioPagado()
            );
        }

        return "OK: entrada comprada correctamente";
    }

    // =========================================================================
    // REGLA DE NEGOCIO 2: una entrada perdida NO se repone ni se reembolsa
    // =========================================================================
    public String reportarPerdida(int id, String usuarioPropietario, boolean administrador) {
        Entrada entrada = obtener(id, usuarioPropietario, administrador);
        if (entrada == null) {
            logger.warn("Intento de reportar pérdida no autorizado o inexistente: entrada {}", id);
            return "ERROR: la entrada no existe o no tienes permiso";
        }
        entrada.setEstado("PERDIDA");
        entradaRepository.save(entrada);
        logger.info("📝 Entrada {} reportada como PERDIDA", id);
        return "La entrada fue marcada como PERDIDA. No se repone ni se reembolsa.";
    }

    // =========================================================================
    // REGLA DE NEGOCIO 3: solo se puede reimprimir si está dañada, NO si está perdida
    // =========================================================================
    public String solicitarReimpresion(int id, String usuarioPropietario, boolean administrador) {
        Entrada entrada = obtener(id, usuarioPropietario, administrador);
        if (entrada == null) {
            logger.warn("Intento de reimpresión no autorizado o inexistente: entrada {}", id);
            return "ERROR: la entrada no existe o no tienes permiso";
        }
        if (entrada.getEstado().equals("PERDIDA")) {
            logger.warn("Intento de reimpresión bloqueado: entrada {} está PERDIDA", id);
            return "ERROR: una entrada PERDIDA no se puede reimprimir";
        }
        entrada.setEstado("REIMPRESA");
        entradaRepository.save(entrada);
        logger.info("🖨️ Entrada {} reimpresa. Costo adicional: S/10", id);
        return "Reimpresion generada. Costo adicional: S/10";
    }

    // =========================================================================
    // REGLA DE NEGOCIO 4: valida si la hora actual todavía permite el ingreso
    // =========================================================================
    public String validarIngreso(int id, String usuarioPropietario, boolean administrador) {
        Entrada entrada = obtener(id, usuarioPropietario, administrador);
        if (entrada == null) {
            logger.warn("Intento de validar ingreso no autorizado o inexistente: entrada {}", id);
            return "ERROR: la entrada no existe o no tienes permiso";
        }
        Evento evento = eventoService.obtener(entrada.getEventoId());
        if (evento == null) {
            logger.warn("Intento de validar ingreso: evento {} no existe", entrada.getEventoId());
            return "ERROR: el evento no existe";
        }
        Estadio estadio = estadioService.obtener(evento.getEstadioId());
        if (estadio == null) {
            logger.warn("Intento de validar ingreso: estadio {} no existe", evento.getEstadioId());
            return "ERROR: el estadio no existe";
        }

        LocalDateTime horaEvento = LocalDateTime.parse(evento.getFecha() + "T" + evento.getHora());
        LocalDateTime horaAperturaPuertas = horaEvento.minusHours(estadio.getHoraAperturaPuertas());
        LocalDateTime ahora = LocalDateTime.now();

        if (ahora.isBefore(horaAperturaPuertas)) {
            logger.info("Ingreso denegado: entrada {}. Puertas aún no abiertas", id);
            return "Todavia no abren las puertas. Apertura: " + horaAperturaPuertas;
        }
        if (ahora.isAfter(horaEvento)) {
            logger.info("Ingreso denegado: entrada {}. Evento ya empezó", id);
            return "El evento ya empezo. El estadio puede negar el ingreso.";
        }

        // Una compra simulada no habilita el acceso real.
        if ("SIMULADO".equals(entrada.getEstadoPago())) {
            return "ERROR: esta entrada es una simulación de prueba y no habilita el acceso";
        }
        // Nota: Aquí validamos que no esté USADA o CANCELADA también
        if (entrada.getEstado().equals("USADA") || entrada.getEstado().equals("CANCELADA")
                || entrada.getEstado().equals("PERDIDA")) {
            return "ERROR: Esta entrada ya fue usada, cancelada o reportada como perdida.";
        }

        logger.info("✅ Ingreso permitido: entrada {} en estadio {}", id, estadio.getNombre());
        return "Ingreso permitido. Puertas de " + estadio.getNombre() + " abiertas desde: " + horaAperturaPuertas;
    }

    // =========================================================================
    // REGLA DE NEGOCIO 5: cuando la persona ya entró físicamente al estadio
    // Usa lock pesimista para evitar que dos escaneos concurrentes marquen
    // la misma entrada como usada dos veces.
    // =========================================================================
    @Transactional
    public String marcarUsada(int id, String usuarioPropietario, boolean administrador) {
        Entrada entrada = entradaRepository.findByIdForUpdate(id)
                .orElse(null);
        if (entrada == null
                || (!administrador && !usuarioPropietario.equals(entrada.getUsuarioPropietario()))) {
            logger.warn("Intento de marcar como usada no autorizado o inexistente: entrada {}", id);
            return "ERROR: la entrada no existe o no tienes permiso";
        }
        if ("SIMULADO".equals(entrada.getEstadoPago())) {
            logger.warn("Intento de marcar como usada: entrada {} es una simulación", id);
            return "ERROR: esta entrada es una simulación de prueba y no habilita el acceso";
        }
        if (entrada.getEstado().equals("PERDIDA") || entrada.getEstado().equals("CANCELADA")) {
            logger.warn("Intento de marcar como usada: entrada {} está en estado inválido", id);
            return "ERROR: una entrada PERDIDA o CANCELADA no puede marcarse como usada";
        }
        if (entrada.getEstado().equals("USADA")) {
            logger.warn("Intento de marcar como usada: entrada {} ya fue usada (doble escaneo)", id);
            return "ERROR: esta entrada ya fue usada anteriormente";
        }
        entrada.setEstado("USADA");
        entradaRepository.save(entrada);
        logger.info("🎟️ Entrada {} marcada como USADA. Persona ingresó al estadio", id);
        return "Entrada marcada como USADA. La persona ya ingreso al estadio.";
    }

    // =========================================================================
    // REGLA DE NEGOCIO 6: "Eliminar" una entrada cambia estado a CANCELADA y libera cupo
    // =========================================================================
    @Transactional
    public String cancelar(int id, String usuarioPropietario, boolean administrador) {
        Entrada entrada = obtener(id, usuarioPropietario, administrador);
        if (entrada == null) {
            logger.warn("Intento de cancelación no autorizado o inexistente: entrada {}", id);
            return "ERROR: la entrada no existe o no tienes permiso";
        }
        if (entrada.getEstado().equals("CANCELADA")) {
            logger.warn("Intento de cancelación: entrada {} ya estaba cancelada", id);
            return "ERROR: la entrada ya estaba cancelada";
        }
        if (entrada.getEstado().equals("USADA")) {
            return "ERROR: no se puede cancelar una entrada que ya fue USADA";
        }

        entrada.setEstado("CANCELADA");
        entradaRepository.save(entrada);

        // Liberamos el asiento para que otro pueda comprarlo
        zonaService.liberarAsiento(entrada.getEventoId(), entrada.getZonaId());
        if (entrada.getFila() != null && entrada.getColumna() != null) {
            asientoEventoService.liberarAsiento(
                    entrada.getEventoId(), entrada.getZonaId(),
                    entrada.getFila(), entrada.getColumna());
        }

        logger.info("❌ Entrada {} CANCELADA. Cupo liberado para evento {}", id, entrada.getEventoId());
        return "Entrada CANCELADA. El cupo de la zona fue liberado para otra persona.";
    }
}