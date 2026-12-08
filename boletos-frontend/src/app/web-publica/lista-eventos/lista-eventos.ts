import {
  ChangeDetectorRef,
  Component,
  OnDestroy,
  OnInit,
  Inject,
  PLATFORM_ID,
} from '@angular/core';
import { CommonModule, isPlatformBrowser } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { BoletosService } from '../../shared/services/boletos';
import { AuthService } from '../../shared/services/auth.service';
import { ComprarEntradaComponent } from '../comprar-entrada/comprar-entrada';

interface Category {
  id: string;
  label: string;
  image: string;
}

@Component({
  selector: 'app-lista-eventos',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule, ComprarEntradaComponent],
  templateUrl: './lista-eventos.html',
  styleUrl: './lista-eventos.css',
})
export class ListaEventosComponent implements OnInit, OnDestroy {
  // --- Eventos desde MySQL ---
  eventos: any[] = [];
  cargando = true;
  mensajeError = '';

  // --- Modal de compra ---
  eventoSeleccionado: any = null;
  mostrarModal = false;
  compraConfirmada = false;

  // --- Modal de Login Contextual ---
  mostrarModalLogin = false;

  // --- Modal de Cierre de Sesión ---
  mostrarModalLogout = false;

  // --- Usuario público logueado con Google ---
  get usuarioPublico() {
    return this.authService.getUsuarioPublico();
  }

  // --- Carrusel Infinito con Barra de Progreso ---
  bannersCarrusel: any[] = [];
  indiceActual = 0;
  progressKey = 0; // Se incrementa para reiniciar la animación CSS de la cápsula
  carruselPausado = false;
  private intervaloCarrusel: any = null;
  readonly duracionSlide = 5000; // 5 segundos exactos

  // --- Buscador Inteligente en Vivo (Autocompletado) ---
  textoBusqueda = '';
  mostrarSugerencias = false;

  // --- Categorías oficiales con fotos subidas por el usuario ---
  categoriaActiva = 'todos';

  categories: Category[] = [
    { id: 'concierto', label: 'Conciertos', image: 'images/cat-conciertos.jpg' },
    { id: 'deporte', label: 'Deportes', image: 'images/cat-deportes.jpg' },
    { id: 'teatro', label: 'Teatros', image: 'images/cat-teatros.jpg' },
    { id: 'cultural', label: 'Culturales', image: 'images/cat-culturales.jpg' },
    { id: 'circo', label: 'Circos e Infantiles', image: 'images/cat-circos.jpg' },
  ];

  constructor(
    private boletosService: BoletosService,
    public authService: AuthService,
    private changeDetector: ChangeDetectorRef,
    @Inject(PLATFORM_ID) private platformId: Object
  ) {}

  ngOnInit(): void {
    if (isPlatformBrowser(this.platformId)) {
      this.cargarEventos();
    } else {
      this.cargando = false;
    }
  }

  ngOnDestroy(): void {
    this.detenerCarrusel();
  }

  // ── Carrusel Infinito ─────────────────────────────────────────
  iniciarCarrusel(): void {
    this.detenerCarrusel();
    if (this.bannersCarrusel.length <= 1) return;

    this.intervaloCarrusel = setInterval(() => {
      this.siguienteSlide();
      this.changeDetector.markForCheck();
    }, this.duracionSlide);
  }

  detenerCarrusel(): void {
    if (this.intervaloCarrusel) {
      clearInterval(this.intervaloCarrusel);
      this.intervaloCarrusel = null;
    }
  }

  siguienteSlide(): void {
    if (this.bannersCarrusel.length === 0) return;
    this.indiceActual = (this.indiceActual + 1) % this.bannersCarrusel.length;
    this.progressKey++;
  }

  anteriorSlide(): void {
    if (this.bannersCarrusel.length === 0) return;
    this.indiceActual =
      (this.indiceActual - 1 + this.bannersCarrusel.length) %
      this.bannersCarrusel.length;
    this.progressKey++;
    this.iniciarCarrusel();
  }

  irASlide(index: number): void {
    this.indiceActual = index;
    this.progressKey++;
    if (!this.carruselPausado) {
      this.iniciarCarrusel();
    }
  }

  togglePausaCarrusel(): void {
    this.carruselPausado = !this.carruselPausado;
    if (this.carruselPausado) {
      this.detenerCarrusel();
    } else {
      this.iniciarCarrusel();
    }
  }

  // ── Buscador Inteligente en Vivo ──────────────────────────────
  get sugerenciasBusqueda(): any[] {
    const q = this.textoBusqueda.trim().toLowerCase();
    if (!q) return [];

    return this.eventos
      .filter((ev) => {
        const nombre = (ev.nombreEvento ?? ev.nombre_evento ?? '').toLowerCase();
        const artista = (ev.artistaPrincipal ?? ev.artista_principal ?? '').toLowerCase();
        const lugar = (ev.lugar ?? '').toLowerCase();
        const tipo = (ev.tipoEvento ?? ev.tipo_evento ?? '').toLowerCase();
        return (
          nombre.includes(q) ||
          artista.includes(q) ||
          lugar.includes(q) ||
          tipo.includes(q)
        );
      })
      .slice(0, 6);
  }

  seleccionarSugerencia(evento: any): void {
    this.mostrarSugerencias = false;
    this.textoBusqueda = '';
    this.abrirCompra(evento);
  }

  cerrarSugerencias(): void {
    // Retraso para permitir click en el item antes de ocultar
    setTimeout(() => {
      this.mostrarSugerencias = false;
      this.changeDetector.markForCheck();
    }, 200);
  }

  // ── Filtros de Categorías y Grilla ────────────────────────────
  filtrarPorCategoria(id: string): void {
    this.filtrarYDesplazar(id);
  }

  filtrarYDesplazar(id: string): void {
    this.categoriaActiva = id;
    if (typeof document !== 'undefined') {
      const elemento = document.getElementById('eventos-destacados');
      if (elemento) {
        elemento.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }
    }
  }

  get eventosFiltrados(): any[] {
    let list = this.eventos;

    if (this.categoriaActiva !== 'todos') {
      list = list.filter((e) => {
        const tipo = (e.tipoEvento ?? e.tipo_evento ?? '').toLowerCase();
        return tipo.includes(this.categoriaActiva.toLowerCase());
      });
    }

    if (this.textoBusqueda.trim()) {
      const q = this.textoBusqueda.trim().toLowerCase();
      list = list.filter((e) => {
        const nombre = (e.nombreEvento ?? e.nombre_evento ?? '').toLowerCase();
        const artista = (e.artistaPrincipal ?? e.artista_principal ?? '').toLowerCase();
        const lugar = (e.lugar ?? '').toLowerCase();
        return nombre.includes(q) || artista.includes(q) || lugar.includes(q);
      });
    }

    return list;
  }

  // ── Cargar Datos desde MySQL y Seleccionar los 10 Eventos Más Próximos ──
  cargarEventos(): void {
    this.cargando = true;
    this.mensajeError = '';
    this.boletosService.obtenerEventos().subscribe({
      next: (data: any[]) => {
        this.eventos = data || [];
        this.cargando = false;

        // Fecha de hoy en formato YYYY-MM-DD
        const hoy = new Date();
        const yyyy = hoy.getFullYear();
        const mm = String(hoy.getMonth() + 1).padStart(2, '0');
        const dd = String(hoy.getDate()).padStart(2, '0');
        const hoyStr = `${yyyy}-${mm}-${dd}`;

        // 1. Filtrar eventos vigentes (que aún no hayan vencido: fecha >= hoy)
        const eventosVigentes = this.eventos.filter((ev) => {
          const f = ev.fecha || ev.horarios?.[0]?.fecha || '';
          return f >= hoyStr;
        });

        // 2. Ordenar cronológicamente de menor a mayor (los más cercanos a la fecha actual primero)
        eventosVigentes.sort((a, b) => {
          const fA = (a.fecha || a.horarios?.[0]?.fecha || '') + 'T' + (a.hora || a.horarios?.[0]?.hora || '00:00:00');
          const fB = (b.fecha || b.horarios?.[0]?.fecha || '') + 'T' + (b.hora || b.horarios?.[0]?.hora || '00:00:00');
          return fA.localeCompare(fB);
        });

        // Mostrar únicamente eventos vigentes también en "Eventos destacados"
        this.eventos = eventosVigentes;

        // 3. Tomar estrictamente los 10 primeros más cercanos
        // Si vencen eventos, los siguientes en cola entrarán automáticamente aquí
        this.bannersCarrusel = eventosVigentes.slice(0, 10);

        this.indiceActual = 0;
        this.progressKey = 0;
        if (this.bannersCarrusel.length > 1) {
          this.iniciarCarrusel();
        } else {
          this.detenerCarrusel();
        }
        this.changeDetector.markForCheck();
      },
      error: (err: any) => {
        console.error('Error al cargar eventos:', err);
        this.mensajeError =
          'No pudimos cargar los eventos. Revisa tu conexión e inténtalo otra vez.';
        this.cargando = false;
        this.bannersCarrusel = [];
        this.detenerCarrusel();
        this.changeDetector.markForCheck();
      },
    });
  }

  // ── Formateador de Fecha Natural en Español ───────────────────
  // Ej: "Viernes 27 de Noviembre - 07:00 pm"
  formatearFechaBonita(fechaStr?: string, horaStr?: string): string {
    if (!fechaStr) return '';
    const dias = [
      'Domingo',
      'Lunes',
      'Martes',
      'Miércoles',
      'Jueves',
      'Viernes',
      'Sábado',
    ];
    const meses = [
      'Enero',
      'Febrero',
      'Marzo',
      'Abril',
      'Mayo',
      'Junio',
      'Julio',
      'Agosto',
      'Septiembre',
      'Octubre',
      'Noviembre',
      'Diciembre',
    ];

    const partes = fechaStr.split('-');
    if (partes.length < 3) return fechaStr;

    const fecha = new Date(
      parseInt(partes[0], 10),
      parseInt(partes[1], 10) - 1,
      parseInt(partes[2], 10)
    );
    const diaSemana = dias[fecha.getDay()];
    const diaNumero = fecha.getDate();
    const mesNombre = meses[fecha.getMonth()];

    let horaFormateada = '';
    if (horaStr) {
      const [hh, mm] = horaStr.split(':');
      const h = parseInt(hh, 10);
      const ampm = h >= 12 ? 'pm' : 'am';
      const h12 = h % 12 === 0 ? 12 : h % 12;
      const hhStr = h12 < 10 ? `0${h12}` : `${h12}`;
      horaFormateada = ` - ${hhStr}:${mm}${ampm}`;
    }

    return `${diaSemana} ${diaNumero} de ${mesNombre}${horaFormateada}`;
  }

  formatFecha(fecha?: string): string {
    return this.formatearFechaBonita(fecha);
  }

  formatHora(hora?: string): string {
    if (!hora) return '';
    const [hh, mm] = hora.split(':');
    const h = parseInt(hh, 10);
    const ampm = h >= 12 ? 'pm' : 'am';
    const h12 = h % 12 === 0 ? 12 : h % 12;
    const hhStr = h12 < 10 ? `0${h12}` : `${h12}`;
    return `${hhStr}:${mm} ${ampm}`;
  }

  getPosterUrl(evento: any): string {
    const raw = evento.imagenUrl ?? evento.imagen_url ?? '';
    if (!raw) return 'images/hero-concierto.webp';
    if (raw.startsWith('data:') || raw.startsWith('http') || raw.startsWith('images/')) {
      return raw;
    }
    return 'data:image/jpeg;base64,' + raw;
  }

  // ── Modal de compra ───────────────────────────────────────────
  abrirCompra(evento: any): void {
    this.eventoSeleccionado = evento;
    this.compraConfirmada = false;
    this.mostrarModal = true;
  }

  cerrarModal(): void {
    this.mostrarModal = false;
    this.eventoSeleccionado = null;
  }

  confirmarCompra(): void {
    this.compraConfirmada = true;
    this.cerrarModal();
  }

  cerrarSesion(): void {
    this.authService.logout();
  }

  // ── Modal de Login Contextual ──────────────────────────────────
  abrirModalLogin(): void {
    this.mostrarModalLogin = true;
  }

  cerrarModalLogin(): void {
    this.mostrarModalLogin = false;
  }

  // ── Modal de Cierre de Sesión (Usuario Público Google) ─────────
  abrirModalLogout(): void {
    this.mostrarModalLogout = true;
  }

  cerrarModalLogout(): void {
    this.mostrarModalLogout = false;
  }

  confirmarLogout(): void {
    this.authService.logoutPublico();
    this.mostrarModalLogout = false;
  }

  iniciarSesionGoogle(): void {
    const clientId = '430698893903-1q62bt47cgvtiebrjhh5hbkordnk08vf.apps.googleusercontent.com';
    const redirectUri = window.location.origin + '/login-usuario';
    const scope = 'openid email profile';
    const responseType = 'code';
    const state = 'google-login';

    const googleUrl =
      `https://accounts.google.com/o/oauth2/v2/auth?` +
      `client_id=${clientId}&` +
      `redirect_uri=${encodeURIComponent(redirectUri)}&` +
      `response_type=${responseType}&` +
      `scope=${encodeURIComponent(scope)}&` +
      `state=${state}&` +
      `access_type=offline&` +
      `prompt=consent`;

    window.location.href = googleUrl;
  }

  irAlInicio(): void {
    this.categoriaActiva = 'todos';
    this.textoBusqueda = '';
    this.mostrarSugerencias = false;
    if (typeof window !== 'undefined') {
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  }
}
