package com.example.demo.service;

import com.example.demo.model.Entrada;
import com.example.demo.model.Estadio;
import com.example.demo.model.Evento;
import com.example.demo.repository.EntradaRepository;
import com.example.demo.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Test del EntradaService siguiendo los principios de TDD (Semana 3).
 *
 * Estos tests validan las reglas de negocio más importantes del sistema de boletería:
 * - Validación de fecha del evento (no vender si ya pasó)
 * - Validación de aforo de zona (no vender si está llena)
 * - Estados de entrada: VIGENTE, PERDIDA, USADA, CANCELADA, REIMPRESA
 *
 * Frase clave para defensa:
 * "Aplicamos principios de TDD para asegurar que las reglas de negocio,
 * como la validación de aforo y fechas, sean robustas y estén libres de errores."
 */
@ExtendWith(MockitoExtension.class)
class EntradaServiceTest {

    @Mock
    private EntradaRepository entradaRepository;

    @Mock
    private ZonaService zonaService;

    @Mock
    private AsientoEventoService asientoEventoService;

    @Mock
    private EventoService eventoService;

    @Mock
    private EstadioService estadioService;

    @Mock
    private EmailService emailService;

    @Mock
    private PaymentGateway paymentGateway;

    @Mock
    private WhatsAppService whatsappService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private EntradaService entradaService;

    @BeforeEach
    void setUp() throws Exception {
        // @InjectMocks no inyecta @Value, se establece manualmente
        java.lang.reflect.Field modoPagoField = EntradaService.class.getDeclaredField("modoPago");
        modoPagoField.setAccessible(true);
        modoPagoField.set(entradaService, "SIMULATED");

        java.lang.reflect.Field whatsappField = EntradaService.class.getDeclaredField("whatsappHabilitado");
        whatsappField.setAccessible(true);
        whatsappField.set(entradaService, false);
    }

    // ------------------------------------------------------------------
    // Datos de prueba reutilizables
    // ------------------------------------------------------------------

    private Entrada crearEntrada(int eventoId, int zonaId) {
        Entrada entrada = new Entrada();
        entrada.setEventoId(eventoId);
        entrada.setZonaId(zonaId);
        entrada.setFila("A");
        entrada.setColumna(1);
        entrada.setNombreUsuario("Juan Pérez");
        entrada.setDocumentoUsuario("12345678");
        entrada.setTipoEntrega("E-TICKET");
        return entrada;
    }

    private Evento crearEventoFuturo() {
        Evento evento = new Evento();
        evento.setId(1);
        evento.setNombreEvento("Final Copa Perú");
        evento.setFecha("2027-12-31");
        evento.setHora("20:00:00");
        evento.setEstadioId(1);
        return evento;
    }

    private Evento crearEventoPasado() {
        Evento evento = new Evento();
        evento.setId(2);
        evento.setNombreEvento("Concierto Pasado");
        evento.setFecha("2020-01-01");
        evento.setHora("18:00:00");
        evento.setEstadioId(1);
        return evento;
    }

    private Estadio crearEstadio() {
        Estadio estadio = new Estadio();
        estadio.setId(1);
        estadio.setNombre("Estadio Nacional");
        estadio.setHoraAperturaPuertas(2);
        return estadio;
    }

    // =========================================================================
    // REGla 1: comprarEntrada() — Validación de fecha y aforo
    // =========================================================================

    @Nested
    @DisplayName("REGla 1: Comprar entrada")
    class ComprarEntradaTests {

        @Test
        @DisplayName("Debe comprar exitosamente cuando el evento es futuro y hay aforo")
        void comprarEntrada_exitoso() {
            // Arrange
            Entrada entrada = crearEntrada(1, 1);
            entrada.setCorreoElectronico("cliente@email.com");
            Evento eventoFuturo = crearEventoFuturo();

            when(eventoService.obtener(1)).thenReturn(eventoFuturo);
            when(zonaService.perteneceAlEvento(eventoFuturo, 1)).thenReturn(true);
            when(zonaService.requiereAsiento(eventoFuturo, 1)).thenReturn(true);
            when(asientoEventoService.reservarAsiento(1, 1, "A", 1, "12345678"))
                    .thenReturn("OK: asiento A1 reservado");
            when(zonaService.ocuparCupoSiDisponible(1, 1)).thenReturn(true);
            when(zonaService.obtener(1)).thenReturn(crearZona(1, 50.0));
            when(paymentGateway.processPayment(anyDouble(), anyString(), anyString()))
                    .thenReturn(new PaymentGateway.PaymentResult(true, "COMPLETED", "Pago simulado exitoso", "SIM-TEST01"));
            when(entradaRepository.save(any(Entrada.class))).thenAnswer(invocation -> {
                Entrada saved = invocation.getArgument(0);
                saved.setId(100); // Simula el ID generado por la base de datos
                return saved;
            });
            doNothing().when(emailService).enviarConfirmacionCompra(anyString(), anyString(), anyString(), anyString(), any(), anyString());

            // Act
            String resultado = entradaService.comprarEntrada(entrada, "user");

            // Assert
            assertEquals("OK: entrada comprada correctamente", resultado);
            assertEquals("VIGENTE", entrada.getEstado());
            assertEquals("SIMULADO", entrada.getEstadoPago());
            assertEquals(50.0, entrada.getPrecioPagado());
            assertEquals("user", entrada.getUsuarioPropietario());
            assertNotNull(entrada.getTicketToken());
            assertTrue(entrada.getTicketToken().length() > 0);
            verify(entradaRepository).save(entrada);
            verify(asientoEventoService).reservarAsiento(1, 1, "A", 1, "12345678");
            verify(zonaService).ocuparCupoSiDisponible(1, 1);
            verify(paymentGateway).processPayment(eq(50.0), anyString(), eq("user"));
            verify(emailService).enviarConfirmacionCompra(eq("cliente@email.com"), eq("Juan Pérez"),
                    eq("Final Copa Perú"), anyString(), eq(50.0), anyString());
        }

        @Test
        @DisplayName("Debe generar ticketToken único en cada compra")
        void comprarEntrada_ticketTokenUnico() {
            // Arrange
            Entrada entrada1 = crearEntrada(1, 1);
            entrada1.setCorreoElectronico("a@email.com");
            Entrada entrada2 = crearEntrada(1, 1);
            entrada2.setCorreoElectronico("b@email.com");
            Evento eventoFuturo = crearEventoFuturo();

            when(eventoService.obtener(1)).thenReturn(eventoFuturo);
            when(zonaService.perteneceAlEvento(eventoFuturo, 1)).thenReturn(true);
            when(zonaService.requiereAsiento(eventoFuturo, 1)).thenReturn(false);
            when(zonaService.ocuparCupoSiDisponible(1, 1)).thenReturn(true);
            when(zonaService.obtener(1)).thenReturn(crearZona(1, 50.0));
            when(paymentGateway.processPayment(anyDouble(), anyString(), anyString()))
                    .thenReturn(new PaymentGateway.PaymentResult(true, "COMPLETED", "Pago simulado exitoso", "SIM-TEST02"));
            when(entradaRepository.save(any(Entrada.class))).thenAnswer(invocation -> {
                Entrada saved = invocation.getArgument(0);
                saved.setId(200);
                return saved;
            });
            doNothing().when(emailService).enviarConfirmacionCompra(anyString(), anyString(), anyString(), anyString(), any(), anyString());

            // Act
            entradaService.comprarEntrada(entrada1, "user");
            entradaService.comprarEntrada(entrada2, "user");

            // Assert
            assertNotNull(entrada1.getTicketToken());
            assertNotNull(entrada2.getTicketToken());
            assertNotEquals(entrada1.getTicketToken(), entrada2.getTicketToken());
        }

        @Test
        @DisplayName("Debe rechazar compra si el evento no existe")
        void comprarEntrada_eventoNoExiste() {
            // Arrange
            Entrada entrada = crearEntrada(999, 1);
            when(eventoService.obtener(999)).thenReturn(null);

            // Act
            String resultado = entradaService.comprarEntrada(entrada, "user");

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("evento no existe"));
            verify(entradaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Debe rechazar compra si el evento ya pasó")
        void comprarEntrada_eventoYaPaso() {
            // Arrange
            Entrada entrada = crearEntrada(2, 1);
            when(eventoService.obtener(2)).thenReturn(crearEventoPasado());

            // Act
            String resultado = entradaService.comprarEntrada(entrada, "user");

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("evento ya pasó"));
            verify(entradaRepository, never()).save(any());
            verify(zonaService, never()).ocuparAsiento(anyInt(), anyInt());
        }

        @Test
        @DisplayName("Debe rechazar compra si la zona no tiene aforo disponible")
        void comprarEntrada_zonaLlena() {
            // Arrange
            Entrada entrada = crearEntrada(1, 1);
            when(eventoService.obtener(1)).thenReturn(crearEventoFuturo());
            when(zonaService.perteneceAlEvento(any(Evento.class), eq(1))).thenReturn(true);
            when(zonaService.requiereAsiento(any(Evento.class), eq(1))).thenReturn(true);
            when(asientoEventoService.reservarAsiento(1, 1, "A", 1, "12345678"))
                    .thenReturn("OK: asiento A1 reservado");
            when(zonaService.ocuparCupoSiDisponible(1, 1)).thenReturn(false);

            // Act
            String resultado = entradaService.comprarEntrada(entrada, "user");

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("aforo disponible"));
            verify(entradaRepository, never()).save(any());
            verify(asientoEventoService).liberarAsiento(1, 1, "A", 1);
        }

        @Test
        @DisplayName("Debe rechazar la compra si el asiento ya está ocupado")
        void comprarEntrada_asientoOcupado() {
            Entrada entrada = crearEntrada(1, 1);
            when(eventoService.obtener(1)).thenReturn(crearEventoFuturo());
            when(zonaService.perteneceAlEvento(any(Evento.class), eq(1))).thenReturn(true);
            when(zonaService.requiereAsiento(any(Evento.class), eq(1))).thenReturn(true);
            when(asientoEventoService.reservarAsiento(1, 1, "A", 1, "12345678"))
                    .thenReturn("ERROR: El asiento A1 ya está ocupado");

            String resultado = entradaService.comprarEntrada(entrada, "user");

            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("ya está ocupado"));
            verify(entradaRepository, never()).save(any());
            verify(zonaService, never()).ocuparCupoSiDisponible(anyInt(), anyInt());
        }

        @Test
        @DisplayName("Debe permitir comprar una zona general sin asiento")
        void comprarEntrada_sinAsientoEnZonaGeneral() {
            Entrada entrada = crearEntrada(1, 1);
            entrada.setFila(null);
            entrada.setColumna(null);
            entrada.setCorreoElectronico("cliente@email.com");
            Evento evento = crearEventoFuturo();
            when(eventoService.obtener(1)).thenReturn(evento);
            when(zonaService.perteneceAlEvento(evento, 1)).thenReturn(true);
            when(zonaService.requiereAsiento(evento, 1)).thenReturn(false);
            when(zonaService.ocuparCupoSiDisponible(1, 1)).thenReturn(true);
            when(zonaService.obtener(1)).thenReturn(crearZona(1, 75.0));
            when(paymentGateway.processPayment(anyDouble(), anyString(), anyString()))
                    .thenReturn(new PaymentGateway.PaymentResult(true, "COMPLETED", "Pago simulado exitoso", "SIM-TEST03"));
            when(entradaRepository.save(any(Entrada.class))).thenAnswer(invocation -> {
                Entrada saved = invocation.getArgument(0);
                saved.setId(101);
                return saved;
            });
            doNothing().when(emailService).enviarConfirmacionCompra(anyString(), anyString(), anyString(), anyString(), any(), anyString());

            String resultado = entradaService.comprarEntrada(entrada, "user");

            assertEquals("OK: entrada comprada correctamente", resultado);
            assertNull(entrada.getFila());
            assertNull(entrada.getColumna());
            assertEquals(75.0, entrada.getPrecioPagado());
            assertEquals("SIMULADO", entrada.getEstadoPago());
            verify(asientoEventoService, never()).reservarAsiento(
                    anyInt(), anyInt(), anyString(), anyInt(), anyString());
            verify(zonaService).ocuparCupoSiDisponible(1, 1);
            verify(paymentGateway).processPayment(eq(75.0), anyString(), eq("user"));
            verify(emailService).enviarConfirmacionCompra(eq("cliente@email.com"), eq("Juan Pérez"),
                    eq("Final Copa Perú"), anyString(), eq(75.0), anyString());
        }

        @Test
        @DisplayName("Debe rechazar la compra si la zona requiere asiento y no se eligió")
        void comprarEntrada_sinAsientoNumerado() {
            Entrada entrada = crearEntrada(1, 1);
            entrada.setFila(null);
            entrada.setColumna(null);
            Evento evento = crearEventoFuturo();
            when(eventoService.obtener(1)).thenReturn(evento);
            when(zonaService.perteneceAlEvento(evento, 1)).thenReturn(true);
            when(zonaService.requiereAsiento(evento, 1)).thenReturn(true);

            String resultado = entradaService.comprarEntrada(entrada, "user");

            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("asiento válido"));
            verify(entradaRepository, never()).save(any());
            verify(asientoEventoService, never()).reservarAsiento(
                    anyInt(), anyInt(), anyString(), anyInt(), anyString());
        }

        private com.example.demo.model.Zona crearZona(int id, double precio) {
            com.example.demo.model.Zona zona = new com.example.demo.model.Zona();
            zona.setId(id);
            zona.setNombre("Zona de prueba");
            zona.setPrecio(precio);
            return zona;
        }
    }

    // =========================================================================
    // REGla 2: reportarPerdida() — Una entrada perdida NO se repone
    // =========================================================================

    @Nested
    @DisplayName("REGla 2: Reportar pérdida")
    class ReportarPerdidaTests {

        @Test
        @DisplayName("Debe marcar la entrada como PERDIDA")
        void reportarPerdida_exitoso() {
            // Arrange
            Entrada entradaExistente = new Entrada(10, 1, 1, "Juan", "12345678", "VIGENTE", "E-TICKET");
            when(entradaRepository.findById(10)).thenReturn(java.util.Optional.of(entradaExistente));
            when(entradaRepository.save(any(Entrada.class))).thenReturn(entradaExistente);

            // Act
            String resultado = entradaService.reportarPerdida(10, "admin", true);

            // Assert
            assertEquals("La entrada fue marcada como PERDIDA. No se repone ni se reembolsa.", resultado);
            assertEquals("PERDIDA", entradaExistente.getEstado());
            verify(entradaRepository).save(entradaExistente);
        }

        @Test
        @DisplayName("Debe retornar error si la entrada no existe")
        void reportarPerdida_noExiste() {
            // Arrange
            when(entradaRepository.findById(999)).thenReturn(java.util.Optional.empty());

            // Act
            String resultado = entradaService.reportarPerdida(999, "admin", true);

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("entrada no existe"));
        }
    }

    // =========================================================================
    // REGla 3: solicitarReimpresion() — Solo si NO está perdida
    // =========================================================================

    @Nested
    @DisplayName("REGla 3: Solicitar reimpresión")
    class SolicitarReimpresionTests {

        @Test
        @DisplayName("Debe permitir reimpresión si la entrada NO está perdida")
        void solicitarReimpresion_exitoso() {
            // Arrange
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "VIGENTE", "FISICA");
            when(entradaRepository.findById(10)).thenReturn(java.util.Optional.of(entrada));
            when(entradaRepository.save(any(Entrada.class))).thenReturn(entrada);

            // Act
            String resultado = entradaService.solicitarReimpresion(10, "admin", true);

            // Assert
            assertTrue(resultado.contains("Reimpresion generada"));
            assertTrue(resultado.contains("S/10"));
            assertEquals("REIMPRESA", entrada.getEstado());
        }

        @Test
        @DisplayName("Debe rechazar reimpresión si la entrada está PERDIDA")
        void solicitarReimpresion_entradaPerdida() {
            // Arrange
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "PERDIDA", "FISICA");
            when(entradaRepository.findById(10)).thenReturn(java.util.Optional.of(entrada));

            // Act
            String resultado = entradaService.solicitarReimpresion(10, "admin", true);

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("PERDIDA"));
        }
    }

    // =========================================================================
    // REGla 4.5: buscarPorTicketToken() — Búsqueda por token QR
    // =========================================================================

    @Nested
    @DisplayName("REGla 4.5: Buscar entrada por ticketToken")
    class BuscarPorTicketTokenTests {

        @Test
        @DisplayName("Debe encontrar la entrada por su ticketToken")
        void buscarPorTicketToken_exitoso() {
            // Arrange
            String token = "test-token-uuid-123";
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "VIGENTE", "E-TICKET");
            entrada.setTicketToken(token);
            entrada.setEstadoPago("COMPLETADO");

            when(entradaRepository.findByTicketToken(token)).thenReturn(entrada);

            // Act
            Entrada resultado = entradaService.buscarPorTicketToken(token);

            // Assert
            assertNotNull(resultado);
            assertEquals(10, resultado.getId());
            assertEquals("Juan", resultado.getNombreUsuario());
        }

        @Test
        @DisplayName("Debe retornar null si el token no existe")
        void buscarPorTicketToken_noEncontrado() {
            // Arrange
            when(entradaRepository.findByTicketToken("token-inexistente")).thenReturn(null);

            // Act
            Entrada resultado = entradaService.buscarPorTicketToken("token-inexistente");

            // Assert
            assertNull(resultado);
        }
    }

    // =========================================================================
    // REGla 5: marcarUsada() — Cuando la persona entra físicamente
    // =========================================================================

    @Nested
    @DisplayName("REGla 5: Marcar entrada como usada")
    class MarcarUsadaTests {

        @Test
        @DisplayName("Debe marcar la entrada como USADA si el pago no es SIMULADO")
        void marcarUsada_exitoso() {
            // Arrange
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "VIGENTE", "E-TICKET");
            entrada.setEstadoPago("COMPLETADO");
            when(entradaRepository.findByIdForUpdate(10)).thenReturn(java.util.Optional.of(entrada));
            when(entradaRepository.save(any(Entrada.class))).thenReturn(entrada);

            // Act
            String resultado = entradaService.marcarUsada(10, "admin", true);

            // Assert
            assertTrue(resultado.contains("USADA"));
            assertEquals("USADA", entrada.getEstado());
        }

        @Test
        @DisplayName("Debe rechazar si el pago es SIMULADO")
        void marcarUsada_pagoSimulado() {
            // Arrange
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "VIGENTE", "E-TICKET");
            entrada.setEstadoPago("SIMULADO");
            when(entradaRepository.findByIdForUpdate(10)).thenReturn(java.util.Optional.of(entrada));

            // Act
            String resultado = entradaService.marcarUsada(10, "admin", true);

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("simulación") || resultado.contains("simulacion"));
            verify(entradaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Debe rechazar si la entrada está PERDIDA")
        void marcarUsada_entradaPerdida() {
            // Arrange
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "PERDIDA", "E-TICKET");
            entrada.setEstadoPago("COMPLETADO");
            when(entradaRepository.findByIdForUpdate(10)).thenReturn(java.util.Optional.of(entrada));

            // Act
            String resultado = entradaService.marcarUsada(10, "admin", true);

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
        }

        @Test
        @DisplayName("Debe rechazar si la entrada ya fue usada (doble escaneo)")
        void marcarUsada_entradaYaUsada() {
            // Arrange
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "USADA", "E-TICKET");
            entrada.setEstadoPago("COMPLETADO");
            when(entradaRepository.findByIdForUpdate(10)).thenReturn(java.util.Optional.of(entrada));

            // Act
            String resultado = entradaService.marcarUsada(10, "admin", true);

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("usada"));
            verify(entradaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Debe rechazar si la entrada está CANCELADA")
        void marcarUsada_entradaCancelada() {
            // Arrange
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "CANCELADA", "E-TICKET");
            entrada.setEstadoPago("COMPLETADO");
            when(entradaRepository.findByIdForUpdate(10)).thenReturn(java.util.Optional.of(entrada));

            // Act
            String resultado = entradaService.marcarUsada(10, "admin", true);

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
        }
    }

    // =========================================================================
    // REGla 6: cancelar() — Libera el cupo de la zona
    // =========================================================================

    @Nested
    @DisplayName("REGla 6: Cancelar entrada")
    class CancelarEntradaTests {

        @Test
        @DisplayName("Debe cancelar la entrada y liberar el asiento")
        void cancelar_exitoso() {
            // Arrange
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "VIGENTE", "E-TICKET");
            entrada.setEstadoPago("COMPLETADO");
            entrada.setFila("B");
            entrada.setColumna(5);
            when(entradaRepository.findById(10)).thenReturn(java.util.Optional.of(entrada));
            when(entradaRepository.save(any(Entrada.class))).thenReturn(entrada);
            doNothing().when(zonaService).liberarAsiento(1, 1);

            // Act
            String resultado = entradaService.cancelar(10, "admin", true);

            // Assert
            assertTrue(resultado.contains("CANCELADA"));
            assertEquals("CANCELADA", entrada.getEstado());
            verify(zonaService).liberarAsiento(1, 1);
            verify(asientoEventoService).liberarAsiento(1, 1, "B", 5);
        }

        @Test
        @DisplayName("Debe rechazar cancelación si ya está CANCELADA")
        void cancelar_yaCancelada() {
            // Arrange
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "CANCELADA", "E-TICKET");
            entrada.setEstadoPago("COMPLETADO");
            when(entradaRepository.findById(10)).thenReturn(java.util.Optional.of(entrada));

            // Act
            String resultado = entradaService.cancelar(10, "admin", true);

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("ya estaba cancelada"));
        }

        @Test
        @DisplayName("Debe rechazar cancelación si ya fue USADA")
        void cancelar_yaUsada() {
            // Arrange
            Entrada entrada = new Entrada(10, 1, 1, "Juan", "12345678", "USADA", "E-TICKET");
            entrada.setEstadoPago("COMPLETADO");
            when(entradaRepository.findById(10)).thenReturn(java.util.Optional.of(entrada));

            // Act
            String resultado = entradaService.cancelar(10, "admin", true);

            // Assert
            assertTrue(resultado.startsWith("ERROR:"));
            assertTrue(resultado.contains("USADA"));
            verify(zonaService, never()).liberarAsiento(anyInt(), anyInt());
        }
    }

    @Nested
    @DisplayName("Propiedad de las entradas")
    class PropiedadEntradaTests {

        @Test
        @DisplayName("Debe listar únicamente las entradas del usuario autenticado")
        void listarEntradasDelUsuario() {
            Entrada propia = crearEntrada(1, 1);
            propia.setUsuarioPropietario("cliente");
            when(entradaRepository.findByUsuarioPropietarioOrCorreoElectronico("cliente", "cliente"))
                    .thenReturn(java.util.List.of(propia));

            var resultado = entradaService.todos("cliente", false);

            assertEquals(java.util.List.of(propia), resultado);
            verify(entradaRepository).findByUsuarioPropietarioOrCorreoElectronico("cliente", "cliente");
            verify(entradaRepository, never()).findAll();
        }

        @Test
        @DisplayName("No debe devolver la entrada de otro usuario por ID")
        void noPuedeConsultarEntradaAjena() {
            Entrada ajena = crearEntrada(1, 1);
            ajena.setUsuarioPropietario("otro-cliente");
            when(entradaRepository.findById(10)).thenReturn(java.util.Optional.of(ajena));

            assertNull(entradaService.obtener(10, "cliente", false));
        }

        @Test
        @DisplayName("No debe permitir cancelar la entrada de otro usuario")
        void noPuedeCancelarEntradaAjena() {
            Entrada ajena = new Entrada(10, 1, 1, "Juan", "12345678", "VIGENTE", "E-TICKET");
            ajena.setUsuarioPropietario("otro-cliente");
            when(entradaRepository.findById(10)).thenReturn(java.util.Optional.of(ajena));

            String resultado = entradaService.cancelar(10, "cliente", false);

            assertTrue(resultado.startsWith("ERROR:"));
            assertEquals("VIGENTE", ajena.getEstado());
            verify(entradaRepository, never()).save(any(Entrada.class));
            verify(zonaService, never()).liberarAsiento(anyInt(), anyInt());
        }
    }
}
