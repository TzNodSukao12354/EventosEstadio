import { Component, Input, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { BoletosService } from '\.\./\.\./shared/services/boletos';

@Component({
  selector: 'app-reporte-ventas',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './reporte-ventas.html',
  styleUrl: './reporte-ventas.css'
})
export class ReporteVentasComponent implements OnInit {
  @Input() eventoId: number = 0;

  reporte: any = null;
  cargando: boolean = false;
  error: string = '';

  constructor(private boletosService: BoletosService) {}

  ngOnInit(): void {
    if (this.eventoId) {
      this.cargarReporte();
    }
  }

  cargarReporte(): void {
    this.cargando = true;
    this.error = '';
    this.reporte = null;

    this.boletosService.obtenerReporteVentas(this.eventoId).subscribe({
      next: (resp: any) => {
        this.reporte = resp;
        this.cargando = false;
      },
      error: (err: any) => {
        this.error = 'No se pudo cargar el reporte. Verifica que tienes permiso para ver este evento.';
        this.cargando = false;
        console.error(err);
      }
    });
  }

  /**
   * Calcula el porcentaje de entradas vendidas respecto al total para una zona.
   */
  porcentajeVendidas(zona: any): number {
    if (!this.reporte || this.reporte.totalEntradas === 0) return 0;
    return Math.round((zona.totalEntradas / this.reporte.totalEntradas) * 100);
  }

  /**
   * Calcula el porcentaje de ingreso de una zona respecto al ingreso total.
   */
  porcentajeIngreso(zona: any): number {
    if (!this.reporte || this.reporte.ingresoEstimado === 0) return 0;
    return Math.round((zona.ingresoEstimado / this.reporte.ingresoEstimado) * 100);
  }

  /**
   * Exporta el reporte a CSV y lo descarga en el navegador.
   */
  exportarCSV(): void {
    if (!this.reporte) return;

    const headers = ['Zona', 'Total', 'Vigentes', 'Usadas', 'Canceladas', 'Simuladas', 'Ingreso estimado (S/)'];
    const rows = this.reporte.porZona.map((z: any) => [
      z.zonaNombre,
      z.totalEntradas,
      z.vigentes,
      z.usadas,
      z.canceladas,
      z.simuladas,
      z.ingresoEstimado.toFixed(2)
    ]);

    // Agregar fila de totales
    rows.push([
      'TOTAL',
      this.reporte.totalEntradas,
      this.reporte.vigentes,
      this.reporte.usadas,
      this.reporte.canceladas,
      this.reporte.simuladas,
      this.reporte.ingresoEstimado.toFixed(2)
    ]);

    const csvContent = [headers.join(','), ...rows.map((r: string[]) => r.join(','))].join('\n');
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `reporte-ventas-${this.reporte.nombreEvento || 'evento'}-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  }
}
