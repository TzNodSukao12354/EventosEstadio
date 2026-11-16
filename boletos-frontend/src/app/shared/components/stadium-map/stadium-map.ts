import {
  Component, Input, Output, EventEmitter,
  OnChanges, SimpleChanges, NgZone, OnDestroy
} from '@angular/core';
import { CommonModule } from '@angular/common';

export interface ZonaMapaInfo {
  id: number;
  nombre: string;
  precio: number;
  aforoMaximo: number;
  aforoActual: number;
  habilitada?: boolean;
}

interface TooltipState {
  visible: boolean;
  x: number;
  y: number;
  zona: ZonaMapaInfo | null;
}

@Component({
  selector: 'app-stadium-map',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './stadium-map.html',
  styleUrl: './stadium-map.css'
})
export class StadiumMapComponent implements OnChanges, OnDestroy {
  @Input() zonas: ZonaMapaInfo[] = [];
  @Input() zonaSeleccionadaId: number | null = null;
  @Input() soloVista: boolean = false; // true = admin preview, false = seleccionable

  @Output() zonaSeleccionada = new EventEmitter<ZonaMapaInfo>();

  tooltip: TooltipState = { visible: false, x: 0, y: 0, zona: null };

  // Map de nombre normalizado → zona del backend
  zonaMap = new Map<string, ZonaMapaInfo>();

  // Sectores estándar del estadio (siempre los mismos para DEPORTES)
  readonly SECTORES = ['ORIENTE', 'SUR', 'OCCIDENTE', 'NORTE', 'PALCOS'];

  private hoverTimer: any = null;

  constructor(private ngZone: NgZone) {}

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['zonas']) {
      this.zonaMap.clear();
      for (const z of this.zonas) {
        this.zonaMap.set(this.normalizar(z.nombre), z);
      }
    }
  }

  ngOnDestroy(): void {
    this.limpiarTimer();
  }

  private normalizar(nombre: string): string {
    return nombre.toUpperCase()
      .normalize('NFD').replace(/[\u0300-\u036f]/g, '');
  }

  getZona(sector: string): ZonaMapaInfo | undefined {
    // Busca por nombre exacto o por coincidencia parcial
    const key = this.normalizar(sector);
    if (this.zonaMap.has(key)) return this.zonaMap.get(key);
    // Partial match: "PALCO BICOLOR" → "PALCOS"
    for (const [k, v] of this.zonaMap) {
      if (k.includes(key) || key.includes(k)) return v;
    }
    return undefined;
  }

  isSeleccionado(sector: string): boolean {
    const zona = this.getZona(sector);
    return !!zona && zona.id === this.zonaSeleccionadaId;
  }

  isDisponible(sector: string): boolean {
    const zona = this.getZona(sector);
    if (!zona) return false;
    if (zona.habilitada === false) return false;
    return zona.aforoActual < zona.aforoMaximo;
  }

  getSectorClass(sector: string): string {
    if (!this.isDisponible(sector)) return 'sector sector--agotado';
    if (this.isSeleccionado(sector)) return 'sector sector--seleccionado';
    return 'sector sector--disponible';
  }

  onMouseEnter(event: MouseEvent, sector: string): void {
    const zona = this.getZona(sector);
    if (!zona) return;
    this.limpiarTimer();
    this.hoverTimer = setTimeout(() => {
      this.ngZone.run(() => {
        const rect = (event.target as SVGElement)
          .closest('svg')!.getBoundingClientRect();
        this.tooltip = {
          visible: true,
          x: event.clientX - rect.left,
          y: event.clientY - rect.top - 10,
          zona
        };
      });
    }, 1000);
  }

  onMouseLeave(): void {
    this.limpiarTimer();
    this.tooltip = { ...this.tooltip, visible: false };
  }

  onMouseMove(event: MouseEvent): void {
    if (this.tooltip.visible) {
      const rect = (event.target as SVGElement)
        .closest('svg')!.getBoundingClientRect();
      this.tooltip = {
        ...this.tooltip,
        x: event.clientX - rect.left,
        y: event.clientY - rect.top - 10
      };
    }
  }

  onClick(sector: string): void {
    if (this.soloVista) return;
    const zona = this.getZona(sector);
    if (!zona || !this.isDisponible(sector)) return;
    this.zonaSeleccionada.emit(zona);
  }

  get disponiblesTotal(): number {
    return this.zonas.reduce((acc, z) => acc + (z.aforoMaximo - z.aforoActual), 0);
  }

  private limpiarTimer(): void {
    if (this.hoverTimer) {
      clearTimeout(this.hoverTimer);
      this.hoverTimer = null;
    }
  }
}

