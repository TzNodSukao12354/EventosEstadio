import { ChangeDetectorRef, Component, EventEmitter, Input, OnInit, Output, Inject, PLATFORM_ID } from '@angular/core';
import { CommonModule, isPlatformBrowser } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { BoletosService } from '../../shared/services/boletos';
import { MapaAsientosComponent } from '../mapa-asientos/mapa-asientos';
import { StadiumMapComponent } from '../../shared/components/stadium-map/stadium-map';

@Component({
  selector: 'app-comprar-entrada',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule, MapaAsientosComponent, StadiumMapComponent],
  templateUrl: './comprar-entrada.html',
  styleUrl: './comprar-entrada.css'
})
export class ComprarEntradaComponent implements OnInit {
  @Input() evento: any = null;
  @Output() cerrado = new EventEmitter<void>();
  @Output() compraCompletada = new EventEmitter<void>();

  nombreUsuario: string = '';
  documentoUsuario: string = '';
  correoElectronico: string = '';
  celular: string = '';
  zonaId: number = 0;
  tipoEntrega: string = 'E-TICKET';
  mensaje: string = '';
  tipoMensaje: string = '';
  cargando: boolean = false;
  cargandoZonas: boolean = false;
  errorZonas: string = '';
  paso: number = 1;
  compraExitosa: boolean = false;

  zonasDisponibles: any[] = [];

  asientoSeleccionado: { fila: string; columna: number; zonaId: number; precio: number } | null = null;
  asientosSeleccionados: Array<{ zonaId: number; zonaNombre: string; fila: string; columna: number; precio: number }> = [];
  cantidadGeneral: number = 1;

  // Pago (YAPE o SIMULADO)
  metodoPago: 'YAPE' | 'SIMULADO' = 'YAPE';
  celularYape: string = '';
  codigoYape: string = '';

  get zonaSeleccionada(): any {
    return this.zonasDisponibles.find((zona) => zona.id === Number(this.zonaId));
  }

  get totalAcumulado(): number {
    if (this.asientosSeleccionados.length > 0) {
      return this.asientosSeleccionados.reduce((acc, item) => acc + Number(item.precio || 0), 0);
    }
    if (this.zonaSeleccionada) {
      return Number(this.zonaSeleccionada.precio || 0) * Math.max(1, Number(this.cantidadGeneral || 1));
    }
    return this.asientoSeleccionado?.precio ?? 0;
  }

  get cantidadEntradas(): number {
    if (this.asientosSeleccionados.length > 0) {
      return this.asientosSeleccionados.length;
    }
    if (this.zonaSeleccionada && !this.zonaSeleccionada.requiereAsiento) {
      return Math.max(1, Number(this.cantidadGeneral || 1));
    }
    return this.asientoSeleccionado ? 1 : 0;
  }

  get superaLimiteYape(): boolean {
    return this.totalAcumulado > 500;
  }

  get precioSeleccionado(): number {
    return this.totalAcumulado;
  }

  constructor(
    private boletosService: BoletosService,
    private changeDetector: ChangeDetectorRef,
    @Inject(PLATFORM_ID) private platformId: Object
  ) {}

  ngOnInit(): void {
    if (isPlatformBrowser(this.platformId) && this.evento) {
      this.cargarZonas();
    }
  }

  cargarZonas(): void {
    this.cargandoZonas = true;
    this.errorZonas = '';
    this.boletosService.obtenerZonasEvento(this.evento.id).subscribe({
      next: (zonas: any[]) => {
        this.zonasDisponibles = zonas;
        if (zonas.length > 0) {
          this.zonaId = zonas[0].id;
        } else {
          this.errorZonas = 'Este evento todavía no tiene zonas configuradas.';
        }
        this.cargandoZonas = false;
        this.changeDetector.markForCheck();
      },
      error: (err: any) => {
        console.error('Error al cargar zonas:', err);
        this.errorZonas = 'No pudimos cargar las zonas. Inténtalo otra vez.';
        this.cargandoZonas = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  continuar(): void {
    this.mensaje = '';
    if (this.paso === 1) {
      if (!this.zonaSeleccionada) {
        this.mensaje = 'Primero elige una zona disponible.';
        this.tipoMensaje = 'danger';
        return;
      }
    }

    if (this.paso === 2) {
      if (this.zonaSeleccionada?.requiereAsiento && this.asientosSeleccionados.length === 0) {
        this.mensaje = 'Selecciona al menos un asiento en el mapa para esta zona.';
        this.tipoMensaje = 'danger';
        return;
      }
      if (!this.nombreUsuario.trim() || !this.documentoUsuario.trim()
          || !this.correoElectronico.trim() || !this.celular.trim()) {
        this.mensaje = 'Completa tu nombre, documento, correo y celular para continuar.';
        this.tipoMensaje = 'danger';
        return;
      }
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      if (!emailRegex.test(this.correoElectronico.trim())) {
        this.mensaje = 'Ingresa un correo electrónico válido.';
        this.tipoMensaje = 'danger';
        return;
      }
      const celularRegex = /^9\d{8}$/;
      if (!celularRegex.test(this.celular.trim())) {
        this.mensaje = 'Ingresa un celular peruano válido (9XXXXXXXX).';
        this.tipoMensaje = 'danger';
        return;
      }
      if (!this.celularYape) {
        this.celularYape = this.celular.trim();
      }
      if (this.superaLimiteYape) {
        this.metodoPago = 'SIMULADO';
      }
    }

    this.paso = Math.min(this.paso + 1, 3);
  }

  volver(): void {
    this.mensaje = '';
    this.paso = Math.max(this.paso - 1, 1);
  }

  onZonaChange(): void {
    const zona = this.zonasDisponibles.find(z => z.id === this.zonaId);
    if (zona) {
      this.asientoSeleccionado = null;
    }
  }

  /** Selección desde el mapa SVG interactivo */
  onZonaSeleccionadaDesdeMap(zona: any): void {
    this.zonaId = zona.id;
    this.asientoSeleccionado = null;
  }

  /** Detecta si el evento es de tipo deportivo para mostrar el mapa de estadio */
  esEventoDeportivo(): boolean {
    if (!this.evento) return false;
    const tipo = (this.evento.tipoEvento || '').toLowerCase();
    return tipo === 'fútbol' || tipo === 'futbol' || tipo === 'deportes' || tipo === 'deporte';
  }

  onAsientoSeleccionado(asiento: { fila: string; columna: number; zonaId: number; precio: number } | null): void {
    this.asientoSeleccionado = asiento;
    if (!asiento) return;
    if (asiento.zonaId !== this.zonaId) {
      this.zonaId = asiento.zonaId;
    }
  }

  onAsientoToggled(asiento: { fila: string; columna: number; zonaId: number; precio: number; zonaNombre: string }): void {
    this.mensaje = '';
    const idx = this.asientosSeleccionados.findIndex(
      (a) => Number(a.zonaId) === Number(asiento.zonaId) && a.fila === asiento.fila && Number(a.columna) === Number(asiento.columna)
    );
    if (idx >= 0) {
      this.asientosSeleccionados = this.asientosSeleccionados.filter((_, i) => i !== idx);
    } else {
      if (this.asientosSeleccionados.length >= 20) {
        this.mensaje = 'Puedes seleccionar como máximo 20 asientos por compra.';
        this.tipoMensaje = 'warning';
        return;
      }
      const zona = this.zonasDisponibles.find((z) => Number(z.id) === Number(asiento.zonaId));
      this.asientosSeleccionados = [
        ...this.asientosSeleccionados,
        {
          zonaId: asiento.zonaId,
          zonaNombre: asiento.zonaNombre || zona?.nombre || `Zona #${asiento.zonaId}`,
          fila: asiento.fila,
          columna: asiento.columna,
          precio: Number(asiento.precio || zona?.precio || 0)
        }
      ];
      this.cantidadGeneral = this.asientosSeleccionados.length;
    }
    this.changeDetector.detectChanges();
  }

  quitarAsiento(index: number): void {
    this.asientosSeleccionados = this.asientosSeleccionados.filter((_, i) => i !== index);
  }

  limpiarAsientos(): void {
    this.asientosSeleccionados = [];
    this.asientoSeleccionado = null;
  }

  comprar(): void {
    this.mensaje = '';
    this.tipoMensaje = '';

    if (!this.nombreUsuario || !this.documentoUsuario || !this.zonaId) {
      this.mensaje = 'Por favor completa todos los campos.';
      this.tipoMensaje = 'danger';
      return;
    }

    if (this.zonaSeleccionada?.requiereAsiento && this.asientosSeleccionados.length === 0) {
      this.mensaje = 'Por favor selecciona al menos un asiento en el mapa.';
      this.tipoMensaje = 'danger';
      return;
    }

    let tokenPago = 'SIMULADO';
    if (this.metodoPago === 'YAPE') {
      if (this.superaLimiteYape) {
        this.mensaje = 'El monto supera el límite de Yape (S/ 500.00). Selecciona "Pago de prueba" o reduce la cantidad.';
        this.tipoMensaje = 'danger';
        return;
      }
      const celYape = this.celularYape.trim();
      const codYape = this.codigoYape.trim();
      if (!/^9\d{8}$/.test(celYape)) {
        this.mensaje = 'Ingresa tu celular de Yape válido (9 dígitos iniciando con 9).';
        this.tipoMensaje = 'danger';
        return;
      }
      if (!/^\d{6}$/.test(codYape)) {
        this.mensaje = 'Ingresa el código de aprobación único de Yape (6 dígitos).';
        this.tipoMensaje = 'danger';
        return;
      }
      tokenPago = `YAPE:${celYape}:${codYape}`;
    }

    this.cargando = true;

    const payload = {
      eventoId: this.evento.id,
      zonaId: this.zonaId,
      cantidad: this.asientosSeleccionados.length > 0 ? this.asientosSeleccionados.length : this.cantidadGeneral,
      asientos: this.asientosSeleccionados.map((a) => ({
        zonaId: a.zonaId,
        fila: a.fila,
        columna: a.columna
      })),
      nombreUsuario: this.nombreUsuario.trim(),
      documentoUsuario: this.documentoUsuario.trim(),
      correoElectronico: this.correoElectronico.trim(),
      celular: this.celular.trim(),
      tipoEntrega: this.tipoEntrega,
      tokenPago
    };

    this.boletosService.comprarEntradasLote(payload).subscribe({
      next: (response: string) => {
        this.cargando = false;
        if (response.startsWith('ERROR:')) {
          this.mensaje = response.replace(/^ERROR:\s*/, '');
          this.tipoMensaje = 'danger';
        } else {
          this.compraExitosa = true;
          this.compraCompletada.emit();
        }
        this.changeDetector.markForCheck();
      },
      error: (err: any) => {
        this.cargando = false;
        this.mensaje = typeof err.error === 'string' && err.error.trim()
          ? err.error.replace(/^ERROR:\s*/, '')
          : 'Error al procesar la compra. Intenta de nuevo.';
        this.tipoMensaje = 'danger';
        console.error(err);
        this.changeDetector.markForCheck();
      }
    });
  }

  cerrar(): void {
    if (!this.compraExitosa) {
      const hayProgreso =
        this.paso > 1 ||
        this.asientosSeleccionados.length > 0 ||
        this.nombreUsuario.trim().length > 0 ||
        this.documentoUsuario.trim().length > 0 ||
        this.correoElectronico.trim().length > 0;

      if (hayProgreso) {
        const confirmado = confirm(
          'Se perderán los procesos y asientos que realizaste. ¿Estás seguro de que quieres salir?'
        );
        if (!confirmado) {
          return;
        }
      }
    }
    this.cerrado.emit();
  }
}
