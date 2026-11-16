import { ChangeDetectorRef, Component, OnInit, Inject, PLATFORM_ID } from '@angular/core';
import { CommonModule, isPlatformBrowser } from '@angular/common';
import { RouterModule } from '@angular/router';
import { forkJoin, map, of, switchMap } from 'rxjs';
import { BoletosService } from '\.\./\.\./shared/services/boletos';
import { AuthService } from '\.\./\.\./shared/services/auth.service';

@Component({
  selector: 'app-mis-entradas',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './mis-entradas.html',
  styleUrl: './mis-entradas.css'
})
export class MisEntradasComponent implements OnInit {
  entradas: any[] = [];
  cargando: boolean = true;
  mensaje: string = '';

  constructor(
    private boletosService: BoletosService,
    public authService: AuthService,
    private changeDetector: ChangeDetectorRef,
    @Inject(PLATFORM_ID) private platformId: Object
  ) {}

  ngOnInit(): void {
    if (isPlatformBrowser(this.platformId)) {
      this.cargarEntradas();
    } else {
      this.cargando = false;
    }
  }

  cargarEntradas(): void {
    this.cargando = true;
    forkJoin({
      entradas: this.boletosService.obtenerEntradas(),
      eventos: this.boletosService.obtenerEventos(),
      estadios: this.boletosService.obtenerEstadios()
    }).pipe(
      switchMap(({ entradas, eventos, estadios }) => {
        const tickets = Array.isArray(entradas) ? entradas : [entradas];
        const eventosPorId = new Map<number, any>();
        eventos.forEach((evento: any) => eventosPorId.set(Number(evento.id), evento));
        const estadiosPorId = new Map<number, any>();
        estadios.forEach((estadio: any) => estadiosPorId.set(Number(estadio.id), estadio));
        const estadioIds = [...new Set(tickets
          .map((entrada: any) => eventosPorId.get(Number(entrada.eventoId))?.estadioId)
          .filter((id: number | undefined): id is number => id !== undefined))];

        const zonas$ = estadioIds.length
          ? forkJoin(estadioIds.map((id) => this.boletosService.obtenerZonas(id)))
          : of([]);

        return zonas$.pipe(map((listasZonas: any[][]) => {
          const zonasPorId = new Map<number, any>();
          listasZonas.flat().forEach((zona: any) => zonasPorId.set(Number(zona.id), zona));
          return tickets.map((entrada: any) => {
            const evento = eventosPorId.get(Number(entrada.eventoId));
            const zona = zonasPorId.get(Number(entrada.zonaId));
            const estadio = evento ? estadiosPorId.get(Number(evento.estadioId)) : undefined;
            return {
              ...entrada,
              nombreEvento: evento?.nombreEvento ?? `Evento #${entrada.eventoId}`,
              fechaEvento: evento?.fecha ?? '',
              horaEvento: evento?.hora ?? '',
              nombreZona: zona?.nombre ?? `Zona #${entrada.zonaId}`,
              nombreEstadio: estadio?.nombre ?? ''
            };
          });
        }));
      })
    ).subscribe({
      next: (entradas) => {
        this.entradas = entradas;
        this.cargando = false;
        this.changeDetector.markForCheck();
      },
      error: (err: any) => {
        console.error('Error al cargar entradas:', err);
        this.mensaje = 'No se pudieron cargar tus entradas. Verifica tu sesión.';
        this.cargando = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  reportarPerdida(id: number): void {
    if (!confirm('¿Estás seguro de reportar esta entrada como perdida? No se puede revertir.')) {
      return;
    }

    this.boletosService.reportarPerdida(id).subscribe({
      next: (response: any) => {
        alert(response);
        this.cargarEntradas();
      },
      error: (err: any) => {
        alert('Error al reportar la pérdida.');
      }
    });
  }

  cancelarEntrada(id: number): void {
    if (!confirm('¿Estás seguro de cancelar esta entrada? Se liberará el asiento y su cupo en la zona.')) {
      return;
    }

    this.boletosService.cancelarEntrada(id).subscribe({
      next: (response: any) => {
        alert(response);
        this.cargarEntradas();
      },
      error: (err: any) => {
        alert('Error al cancelar la entrada.');
      }
    });
  }

  getEstadoBadge(estados: string): string {
    switch (estados) {
      case 'VIGENTE': return 'bg-success';
      case 'PERDIDA': return 'bg-danger';
      case 'USADA': return 'bg-secondary';
      case 'CANCELADA': return 'bg-dark';
      case 'REIMPRESA': return 'bg-warning text-dark';
      default: return 'bg-info';
    }
  }

  cerrarSesion(): void {
    this.authService.logoutPublico();
    window.location.href = '/eventos';
  }
}
