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

  get zonaSeleccionada(): any {
    return this.zonasDisponibles.find((zona) => zona.id === Number(this.zonaId));
  }

  get precioSeleccionado(): number {
    return this.asientoSeleccionado?.precio ?? Number(this.zonaSeleccionada?.precio ?? 0);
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
    if (this.paso === 1 && (!this.zonaSeleccionada
        || (this.zonaSeleccionada.requiereAsiento && !this.asientoSeleccionado))) {
      this.mensaje = this.zonaSeleccionada
        ? 'Primero elige un asiento disponible para esta zona.'
        : 'Primero elige una zona disponible.';
      this.tipoMensaje = 'danger';
      return;
    }

    if (this.paso === 2) {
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

  comprar(): void {
    this.mensaje = '';
    this.tipoMensaje = '';

    if (!this.nombreUsuario || !this.documentoUsuario || !this.zonaId) {
      this.mensaje = 'Por favor completa todos los campos.';
      this.tipoMensaje = 'danger';
      return;
    }

    if (this.zonaSeleccionada?.requiereAsiento && !this.asientoSeleccionado) {
      this.mensaje = 'Por favor selecciona un asiento en el mapa.';
      this.tipoMensaje = 'danger';
      return;
    }

    this.cargando = true;

    const entrada = {
      eventoId: this.evento.id,
      zonaId: this.zonaId,
      nombreUsuario: this.nombreUsuario,
      documentoUsuario: this.documentoUsuario,
      correoElectronico: this.correoElectronico.trim(),
      celular: this.celular.trim(),
      tipoEntrega: this.tipoEntrega,
      fila: this.asientoSeleccionado?.fila ?? null,
      columna: this.asientoSeleccionado?.columna ?? null
    };

    this.boletosService.comprarEntradaConAsiento(entrada).subscribe({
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
    this.cerrado.emit();
  }
}
