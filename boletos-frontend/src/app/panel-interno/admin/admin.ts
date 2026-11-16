import { Component, OnInit, AfterViewInit, Inject, PLATFORM_ID, ChangeDetectorRef } from '@angular/core';
import { CommonModule, isPlatformBrowser, SlicePipe } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { BoletosService } from '../../shared/services/boletos';
import { AuthService } from '../../shared/services/auth.service';

declare var seatsio: any;

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule, SlicePipe],
  templateUrl: './admin.html',
  styleUrl: './admin.css'
})
export class AdminComponent implements OnInit, AfterViewInit {
  // Datos
  eventos: any[] = [];
  estadios: any[] = [];
  zonas: any[] = [];

  // Formularios
  nuevoEvento: any = {
    nombreEvento: '',
    tipoEvento: 'concierto',
    equipoLocal: '',
    equipoVisitante: '',
    artistaPrincipal: '',
    estadioId: 1,
    fecha: '',
    hora: '',
    fase: '',
    imagenUrl: ''
  };

  // Horarios y funciones múltiples para el mismo evento
  horariosEvento: Array<{ fecha: string; hora: string }> = [
    { fecha: '', hora: '' }
  ];

  mensajeAlerta: { tipo: 'danger' | 'success'; texto: string } | null = null;

  mostrarMensaje(tipo: 'danger' | 'success', texto: string): void {
    this.mensajeAlerta = { tipo, texto };
    setTimeout(() => {
      if (this.mensajeAlerta?.texto === texto) {
        this.mensajeAlerta = null;
        this.cdr.detectChanges();
      }
    }, 6000);
    this.cdr.detectChanges();
  }

  agregarHorario(): void {
    this.horariosEvento.push({ fecha: '', hora: '' });
  }

  eliminarHorario(index: number): void {
    if (this.horariosEvento.length > 1) {
      this.horariosEvento.splice(index, 1);
    }
  }

  // Tabla Dinámica de Precios y Zonas del Evento
  zonasNuevoEvento: Array<{
    nombre: string;
    color: string;
    precio: number;
    aforoMaximo: number;
  }> = [
    { nombre: 'Platinum', color: '#EAB308', precio: 180.00, aforoMaximo: 200 },
    { nombre: 'VIP / Control', color: '#64748B', precio: 120.00, aforoMaximo: 350 },
    { nombre: 'General', color: '#024DDF', precio: 70.00, aforoMaximo: 600 },
    { nombre: 'Cultural', color: '#16A34A', precio: 40.00, aforoMaximo: 800 }
  ];

  agregarZonaFila(): void {
    this.zonasNuevoEvento.push({
      nombre: '',
      color: '#FF6B35',
      precio: 50.00,
      aforoMaximo: 200
    });
  }

  eliminarZonaFila(index: number): void {
    if (this.zonasNuevoEvento.length > 1) {
      this.zonasNuevoEvento.splice(index, 1);
    }
  }

  nuevoEstadio: any = {
    nombre: '',
    ciudad: '',
    pais: '',
    capacidad: 0,
    horaAperturaPuertas: 2
  };

  nuevaZona: any = {
    estadioId: 1,
    nombre: '',
    precio: 0,
    aforoMaximo: 0,
    aforoActual: 0,
    requiereAsiento: false
  };

  // Edición
  editandoEvento: any = null;
  editandoEstadio: any = null;
  editandoZona: any = null;
  eventoZonaSeleccionadoId: number | null = null;

  // UI
  tabActiva: string = 'eventos';

  // Pestañas y Filtros del Historial de Eventos
  vistaEvento: 'crear' | 'historial' = 'crear';
  filtroCategoriaHistorial: string = 'Todos';
  filtroEstadoHistorial: 'TODOS' | 'ACTIVO' | 'FINALIZADO' = 'TODOS';
  busquedaHistorial: string = '';
  eventoEditandoId: number | null = null;

  // Fecha mínima (hoy en adelante, para anular días pasados)
  readonly fechaMinima: string = new Date().toISOString().split('T')[0];

  // Póster oficial y vista previa
  posterPreview: string | null = null;

  // Google Maps reactivo
  mapsQuery: string = 'Estadio Alejandro Villanueva, Lima';
  mapUrl!: SafeResourceUrl;

  // Seats.io reactivo
  chartInstance: any = null;
  mapaSeatsCargado: boolean = false;
  seatsEventKey: string = '484e01b7-a8ff-4f9e-9955-f767bd909d59';
  readonly seatsWorkspaceKey: string = '33429b9e-2738-4a9d-a996-276f0d5e8077';

  constructor(
    private boletosService: BoletosService,
    public authService: AuthService,
    private sanitizer: DomSanitizer,
    private cdr: ChangeDetectorRef,
    @Inject(PLATFORM_ID) private platformId: Object
  ) {
    this.actualizarMapaGoogle();
  }

  // 1. Subida de póster optimizada: comprime a formato ligero e instantáneo
  onFileSelected(event: any): void {
    const file = event.target.files?.[0];
    if (!file) return;

    if (!file.type.startsWith('image/')) {
      this.mostrarMensaje('danger', 'Por favor selecciona un archivo de imagen válido.');
      return;
    }

    const reader = new FileReader();
    reader.onload = (e: any) => {
      const img = new Image();
      img.onload = () => {
        // Redimensionar automáticamente a un máximo de 900px para que cargue al instante
        const maxDim = 900;
        let width = img.width;
        let height = img.height;

        if (width > maxDim || height > maxDim) {
          if (width > height) {
            height = Math.round((height * maxDim) / width);
            width = maxDim;
          } else {
            width = Math.round((width * maxDim) / height);
            height = maxDim;
          }
        }

        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        const ctx = canvas.getContext('2d');
        if (ctx) {
          ctx.drawImage(img, 0, 0, width, height);
          const compressed = canvas.toDataURL('image/jpeg', 0.85);
          this.posterPreview = compressed;
          this.nuevoEvento.imagenUrl = compressed;
        } else {
          this.posterPreview = e.target.result as string;
          this.nuevoEvento.imagenUrl = this.posterPreview;
        }
        // Disparar detección de cambios de inmediato sin requerir clic del mouse
        this.cdr.detectChanges();
      };
      img.src = e.target.result;
    };
    reader.readAsDataURL(file);
  }

  quitarPoster(event?: Event): void {
    if (event) event.stopPropagation();
    this.posterPreview = null;
    this.nuevoEvento.imagenUrl = '';
    this.cdr.detectChanges();
  }

  // 2. Google Maps reactivo
  actualizarMapaGoogle(): void {
    const query = this.mapsQuery.trim() || 'Lima, Peru';
    const url = `https://maps.google.com/maps?q=${encodeURIComponent(query)}&t=&z=15&ie=UTF8&iwloc=&output=embed`;
    this.mapUrl = this.sanitizer.bypassSecurityTrustResourceUrl(url);
  }

  normalizarColorHex(color?: string): string {
    if (!color) return '#024DDF';
    if (color.startsWith('#')) {
      if (color.length === 7) return color;
      if (color.length === 4) {
        return `#${color[1]}${color[1]}${color[2]}${color[2]}${color[3]}${color[3]}`;
      }
    }
    return color.startsWith('#') ? color.slice(0, 7) : '#024DDF';
  }

  // 3. Cargar mapa de Seats.io y sincronizar zonas automáticamente
  cargarMapaSeats(): void {
    const key = this.seatsEventKey ? this.seatsEventKey.trim() : '';
    if (!key) {
      this.mostrarMensaje('danger', 'Por favor ingresa el Event Key de Seats.io.');
      return;
    }

    if (this.chartInstance) {
      try {
        this.chartInstance.destroy();
      } catch (e) {
        console.warn('Error al destruir gráfico previo de Seats.io:', e);
      }
      this.chartInstance = null;
    }

    this.mapaSeatsCargado = true;
    this.cdr.detectChanges();

    setTimeout(() => {
      if (typeof seatsio === 'undefined') {
        console.warn('Seats.io chart.js aún no está disponible');
        return;
      }

      const container = document.getElementById('seatsio-container');
      if (!container) return;

      try {
        this.chartInstance = new seatsio.SeatingChart({
          divId: 'seatsio-container',
          workspaceKey: this.seatsWorkspaceKey,
          event: key,
          region: 'sa',
          language: 'es',
          onChartRendered: (createdChart: any) => {
            createdChart.listCategories(async (categorias: any[]) => {
              if (categorias && categorias.length > 0) {
                const zonas = [];
                for (const cat of categorias) {
                  let aforo = 0;
                  const labels = [
                    cat.label,
                    cat.label?.toUpperCase(),
                    cat.label?.toLowerCase(),
                    String(cat.key)
                  ].filter(Boolean);

                  for (const lbl of labels) {
                    try {
                      const obj = await createdChart.findObject(lbl);
                      if (obj) {
                        if (typeof obj.capacity === 'number' && obj.capacity > 0) {
                          aforo = obj.capacity;
                          break;
                        } else if (typeof obj.numFree === 'number') {
                          aforo = (obj.numFree || 0) + (obj.numBooked || 0);
                          if (aforo > 0) break;
                        }
                      }
                    } catch {
                      // Objeto no encontrado con ese identificador
                    }
                  }

                  zonas.push({
                    color: this.normalizarColorHex(cat.color),
                    nombre: cat.label,
                    precio: 50.00,
                    aforoMaximo: aforo || cat.capacity || cat.totalCount || 100
                  });
                }

                this.zonasNuevoEvento = zonas;
                this.cdr.detectChanges();
              }
            });
          }
        }).render();
      } catch (err) {
        console.error('Error al renderizar Seats.io:', err);
      }
    }, 100);
  }

  ngOnInit(): void {
    if (isPlatformBrowser(this.platformId)) {
      this.cargarTodo();
    }
  }

  ngAfterViewInit(): void {
    if (isPlatformBrowser(this.platformId)) {
      // Cargar Seats.io automáticamente una vez inicializada la vista
      setTimeout(() => {
        this.cargarMapaSeats();
      }, 350);
    }
  }

  cargarTodo(): void {
    this.cargarEventos();
    this.cargarEstadios();
    this.cargarZonas();
  }

  // ===== EVENTOS =====

  cargarEventos(): void {
    this.boletosService.obtenerEventos().subscribe({
      next: (data: any[]) => {
        this.eventos = data;
        if (this.authService.isOrganizer()) {
          if (!this.eventos.some((evento) => evento.id === this.eventoZonaSeleccionadoId)) {
            this.eventoZonaSeleccionadoId = this.eventos[0]?.id ?? null;
          }
          this.cargarZonas();
        }
      },
      error: (err: any) => console.error('Error al cargar eventos:', err)
    });
  }

  crearEvento(): void {
    if (!this.nuevoEvento.nombreEvento || !this.nuevoEvento.nombreEvento.trim()) {
      this.mostrarMensaje('danger', 'Por favor ingresa el nombre del evento antes de guardarlo.');
      return;
    }

    const horariosValidos = this.horariosEvento.filter(h => h.fecha && h.hora);
    if (horariosValidos.length === 0) {
      this.mostrarMensaje('danger', 'Por favor completa al menos una función con fecha y hora.');
      return;
    }

    // MODO EDICIÓN: Si estamos editando un evento existente por ID
    if (this.eventoEditandoId) {
      const h = horariosValidos[0];
      const payload = {
        ...this.nuevoEvento,
        artistaPrincipal: this.nuevoEvento.tipoEvento === 'concierto' ? this.nuevoEvento.artistaPrincipal : null,
        equipoLocal: (this.nuevoEvento.tipoEvento === 'fútbol' || this.nuevoEvento.tipoEvento === 'deportes') ? this.nuevoEvento.equipoLocal : null,
        equipoVisitante: (this.nuevoEvento.tipoEvento === 'fútbol' || this.nuevoEvento.tipoEvento === 'deportes') ? this.nuevoEvento.equipoVisitante : null,
        fecha: h.fecha,
        hora: h.hora
      };

      this.boletosService.actualizarEvento(this.eventoEditandoId, payload).subscribe({
        next: () => {
          // Si hay zonas, guardarlas
          if (this.eventoEditandoId && this.zonasNuevoEvento.length > 0) {
            for (const z of this.zonasNuevoEvento) {
              if (z.nombre && z.nombre.trim()) {
                this.boletosService.crearZonaEvento(this.eventoEditandoId, {
                  nombre: z.nombre.trim(),
                  precio: z.precio,
                  aforoMaximo: z.aforoMaximo,
                  aforoActual: 0,
                  estadioId: this.nuevoEvento.estadioId,
                  requiereAsiento: false
                }).subscribe({
                  error: (e) => console.warn('Aviso zona al actualizar:', e)
                });
              }
            }
          }

          this.cargarEventos();
          this.eventoEditandoId = null;
          this.resetFormularioEvento();
          this.vistaEvento = 'historial';
          this.mostrarMensaje('success', '¡Evento actualizado exitosamente en MySQL!');
        },
        error: (err: any) => {
          console.error('Error al actualizar evento:', err);
          const detalle = err?.error?.message || err?.statusText || 'Error al conectar con el servidor';
          this.mostrarMensaje('danger', `No se pudo actualizar el evento: ${detalle}`);
        }
      });
      return;
    }

    // Validar si existe la misma fecha Y la misma hora en dos funciones
    const mapaHoras = new Set<string>();
    for (const h of horariosValidos) {
      const clave = `${h.fecha}__${h.hora}`;
      if (mapaHoras.has(clave)) {
        this.mostrarMensaje(
          'danger',
          `Conflicto de horario: Ya tienes una función asignada el ${h.fecha} a las ${h.hora}. Las funciones en la misma fecha deben tener horas distintas.`
        );
        return;
      }
      mapaHoras.add(clave);
    }

    let creados = 0;
    for (const h of horariosValidos) {
      const eventoPayload = {
        ...this.nuevoEvento,
        artistaPrincipal: this.nuevoEvento.tipoEvento === 'concierto' ? this.nuevoEvento.artistaPrincipal : null,
        equipoLocal: (this.nuevoEvento.tipoEvento === 'fútbol' || this.nuevoEvento.tipoEvento === 'deportes') ? this.nuevoEvento.equipoLocal : null,
        equipoVisitante: (this.nuevoEvento.tipoEvento === 'fútbol' || this.nuevoEvento.tipoEvento === 'deportes') ? this.nuevoEvento.equipoVisitante : null,
        fecha: h.fecha,
        hora: h.hora
      };

      this.boletosService.crearEvento(eventoPayload).subscribe({
        next: (eventoCreado: any) => {
          const eventoId = eventoCreado?.id || (eventoCreado as any);
          if (eventoId && this.zonasNuevoEvento.length > 0) {
            for (const z of this.zonasNuevoEvento) {
              if (z.nombre && z.nombre.trim()) {
                this.boletosService.crearZonaEvento(eventoId, {
                  nombre: z.nombre.trim(),
                  precio: z.precio,
                  aforoMaximo: z.aforoMaximo,
                  aforoActual: 0,
                  estadioId: this.nuevoEvento.estadioId,
                  requiereAsiento: false
                }).subscribe({
                  error: (e: any) => console.warn('Zona guardada con aviso:', e)
                });
              }
            }
          }
          creados++;
          if (creados === horariosValidos.length) {
            this.cargarEventos();
            this.resetFormularioEvento();
            this.vistaEvento = 'historial';
            this.mostrarMensaje(
              'success',
              `¡Excelente! Se ${creados === 1 ? 'creó el evento' : 'crearon ' + creados + ' funciones'} exitosamente. Ahora lo puedes ver en el Historial.`
            );
          }
        },
        error: (err: any) => {
          console.error('Error al crear evento:', err);
          let detalle = 'Error desconocido';
          if (typeof err?.error === 'string') {
            detalle = err.error;
          } else if (err?.error?.message) {
            detalle = err.error.message;
          } else if (err?.status === 403) {
            detalle = 'Sesión caducada o sin permisos de Administrador. Por favor cierra sesión y vuelve a ingresar.';
          } else if (err?.status) {
            detalle = `Error ${err.status} del servidor`;
          }
          this.mostrarMensaje('danger', `No se pudo crear el evento: ${detalle}`);
        }
      });
    }
  }

  // ===== MÉTODOS DEL HISTORIAL =====

  cambiarVistaEvento(vista: 'crear' | 'historial'): void {
    this.vistaEvento = vista;
    if (vista === 'historial') {
      this.cargarEventos();
    }
  }

  get eventosFiltradosHistorial(): any[] {
    const hoy = new Date().toISOString().split('T')[0];
    return this.eventos.filter(ev => {
      const tipo = (ev.tipoEvento || ev.tipo_evento || '').toLowerCase();
      const coincideCat = this.filtroCategoriaHistorial === 'Todos' ||
        tipo.includes(this.filtroCategoriaHistorial.toLowerCase()) ||
        (this.filtroCategoriaHistorial === 'Deportes' && (tipo.includes('fútbol') || tipo.includes('deporte')));

      const fechaEv = ev.fecha || '';
      const estaFinalizado = fechaEv ? (fechaEv < hoy) : false;
      const coincideEstado = this.filtroEstadoHistorial === 'TODOS' ||
        (this.filtroEstadoHistorial === 'FINALIZADO' && estaFinalizado) ||
        (this.filtroEstadoHistorial === 'ACTIVO' && !estaFinalizado);

      const busq = this.busquedaHistorial.trim().toLowerCase();
      const coincideBusq = !busq ||
        (ev.nombreEvento || ev.nombre_evento || '').toLowerCase().includes(busq) ||
        (ev.artistaPrincipal || '').toLowerCase().includes(busq) ||
        (ev.lugar || '').toLowerCase().includes(busq);

      return coincideCat && coincideEstado && coincideBusq;
    });
  }

  cargarEventoAlFormulario(ev: any, esReutilizacion: boolean): void {
    this.eventoEditandoId = esReutilizacion ? null : ev.id;

    this.nuevoEvento = {
      nombreEvento: ev.nombreEvento || ev.nombre_evento || '',
      tipoEvento: ev.tipoEvento || ev.tipo_evento || 'concierto',
      equipoLocal: ev.equipoLocal || '',
      equipoVisitante: ev.equipoVisitante || '',
      artistaPrincipal: ev.artistaPrincipal || '',
      estadioId: ev.estadioId || (this.estadios[0]?.id ?? 1),
      fecha: esReutilizacion ? '' : (ev.fecha || ''),
      hora: esReutilizacion ? '' : (ev.hora || ''),
      fase: ev.fase || '',
      imagenUrl: ev.imagenUrl || ev.imagen_url || ''
    };

    this.posterPreview = ev.imagenUrl || ev.imagen_url || null;

    if (esReutilizacion) {
      this.horariosEvento = [{ fecha: '', hora: '' }];
    } else {
      this.horariosEvento = [{ fecha: ev.fecha || '', hora: ev.hora || '' }];
    }

    if (ev.seatsioEventKey || ev.seatsio_event_key) {
      this.seatsEventKey = ev.seatsioEventKey || ev.seatsio_event_key;
    }

    // Cargar zonas del evento
    if (ev.id) {
      this.boletosService.obtenerZonasEvento(ev.id).subscribe({
        next: (zonas: any[]) => {
          if (zonas && zonas.length > 0) {
            this.zonasNuevoEvento = zonas.map(z => ({
              nombre: z.nombre,
              color: '#FF6B35',
              precio: z.precio,
              aforoMaximo: z.aforoMaximo
            }));
          }
          this.cdr.detectChanges();
        },
        error: (e) => console.warn('Aviso al cargar zonas del evento:', e)
      });
    }

    this.vistaEvento = 'crear';
    const msg = esReutilizacion
      ? `Plantilla cargada para "${this.nuevoEvento.nombreEvento}". Asigna la nueva fecha/hora y haz clic en "Crear Evento".`
      : `Modificando evento #${ev.id} "${this.nuevoEvento.nombreEvento}". Haz tus cambios y haz clic en "Guardar Cambios".`;
    this.mostrarMensaje('success', msg);
    if (typeof window !== 'undefined') {
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  }

  cancelarEdicionFormulario(): void {
    this.eventoEditandoId = null;
    this.resetFormularioEvento();
    this.mostrarMensaje('success', 'Formulario reiniciado para crear un evento nuevo.');
  }

  editarEvento(evento: any): void {
    this.editandoEvento = { ...evento };
  }

  guardarEventoEditado(): void {
    if (!this.editandoEvento) return;
    this.boletosService.actualizarEvento(this.editandoEvento.id, this.editandoEvento).subscribe({
      next: () => {
        this.cargarEventos();
        this.editandoEvento = null;
        alert('✅ Evento actualizado exitosamente');
      },
      error: (err: any) => {
        console.error('Error al actualizar evento:', err);
        alert('❌ Error al actualizar evento');
      }
    });
  }

  eliminarEvento(id: number): void {
    if (!confirm('¿Estás seguro de eliminar este evento?')) return;
    this.boletosService.eliminarEvento(id).subscribe({
      next: () => {
        this.cargarEventos();
        alert('✅ Evento eliminado');
      },
      error: (err: any) => {
        console.error('Error al eliminar evento:', err);
        alert('❌ Error al eliminar evento');
      }
    });
  }

  publicarEvento(id: number): void {
    this.boletosService.publicarEvento(id).subscribe({
      next: () => {
        this.cargarEventos();
        alert('✅ Evento publicado. Ya es visible para compradores.');
      },
      error: (err: any) => {
        console.error('Error al publicar evento:', err);
        alert('❌ No se pudo publicar el evento');
      }
    });
  }

  cancelarEdicionEvento(): void {
    this.editandoEvento = null;
  }

  resetFormularioEvento(): void {
    this.nuevoEvento = {
      nombreEvento: '',
      tipoEvento: 'concierto',
      equipoLocal: '',
      equipoVisitante: '',
      artistaPrincipal: '',
      estadioId: 1,
      fecha: '',
      hora: '',
      fase: '',
      imagenUrl: ''
    };
    this.posterPreview = null;
    this.horariosEvento = [{ fecha: '', hora: '' }];
  }

  // ===== ESTADIOS =====

  cargarEstadios(): void {
    this.boletosService.obtenerEstadios().subscribe({
      next: (data: any[]) => {
        this.estadios = data;
        if (!this.estadios.some((estadio) => estadio.id === this.nuevoEvento.estadioId)) {
          this.nuevoEvento.estadioId = this.estadios[0]?.id ?? 0;
        }
        if (!this.estadios.some((estadio) => estadio.id === this.nuevaZona.estadioId)) {
          this.nuevaZona.estadioId = this.estadios[0]?.id ?? 0;
        }
      },
      error: (err: any) => console.error('Error al cargar estadios:', err)
    });
  }

  crearEstadio(): void {
    this.boletosService.crearEstadio(this.nuevoEstadio).subscribe({
      next: () => {
        this.cargarEstadios();
        this.resetFormularioEstadio();
        alert('✅ Estadio creado exitosamente');
      },
      error: (err: any) => {
        console.error('Error al crear estadio:', err);
        alert('❌ Error al crear estadio');
      }
    });
  }

  editarEstadio(estadio: any): void {
    this.editandoEstadio = { ...estadio };
  }

  guardarEstadioEditado(): void {
    if (!this.editandoEstadio) return;
    this.boletosService.actualizarEstadio(this.editandoEstadio.id, this.editandoEstadio).subscribe({
      next: () => {
        this.cargarEstadios();
        this.editandoEstadio = null;
        alert('✅ Estadio actualizado exitosamente');
      },
      error: (err: any) => {
        console.error('Error al actualizar estadio:', err);
        alert('❌ Error al actualizar estadio');
      }
    });
  }

  eliminarEstadio(id: number): void {
    if (!confirm('¿Estás seguro de eliminar este estadio?')) return;
    this.boletosService.eliminarEstadio(id).subscribe({
      next: () => {
        this.cargarEstadios();
        alert('✅ Estadio eliminado');
      },
      error: (err: any) => {
        console.error('Error al eliminar estadio:', err);
        alert('❌ Error al eliminar estadio');
      }
    });
  }

  cancelarEdicionEstadio(): void {
    this.editandoEstadio = null;
  }

  resetFormularioEstadio(): void {
    this.nuevoEstadio = {
      nombre: '',
      ciudad: '',
      pais: '',
      capacidad: 0,
      horaAperturaPuertas: 2
    };
  }

  // ===== ZONAS =====

  cargarZonas(): void {
    if (this.authService.isOrganizer()) {
      if (this.eventoZonaSeleccionadoId === null) {
        this.zonas = [];
        return;
      }
      this.boletosService.obtenerZonasEvento(this.eventoZonaSeleccionadoId).subscribe({
        next: (data: any[]) => this.zonas = data,
        error: (err: any) => console.error('Error al cargar zonas del evento:', err)
      });
      return;
    }
    this.boletosService.obtenerTodasLasZonas().subscribe({
      next: (data: any) => this.zonas = data,
      error: (err: any) => console.error('Error al cargar zonas:', err)
    });
  }

  seleccionarEventoParaZonas(eventoId: number | null): void {
    this.eventoZonaSeleccionadoId = eventoId;
    this.editandoZona = null;
    this.cargarZonas();
  }

  crearZona(): void {
    if (this.authService.isOrganizer() && this.eventoZonaSeleccionadoId === null) {
      alert('Selecciona uno de tus eventos primero.');
      return;
    }
    const crear = this.authService.isOrganizer()
      ? this.boletosService.crearZonaEvento(this.eventoZonaSeleccionadoId!, this.nuevaZona)
      : this.boletosService.crearZona(this.nuevaZona);
    crear.subscribe({
      next: () => {
        this.cargarZonas();
        this.resetFormularioZona();
        alert('✅ Zona creada exitosamente');
      },
      error: (err: any) => {
        console.error('Error al crear zona:', err);
        alert('❌ Error al crear zona');
      }
    });
  }

  editarZona(zona: any): void {
    this.editandoZona = { ...zona };
  }

  guardarZonaEditada(): void {
    if (!this.editandoZona) return;
    const actualizar = this.authService.isOrganizer()
      ? this.boletosService.actualizarZonaEvento(
          this.editandoZona.eventoId, this.editandoZona.id, this.editandoZona)
      : this.boletosService.actualizarZona(this.editandoZona.id, this.editandoZona);
    actualizar.subscribe({
      next: () => {
        this.cargarZonas();
        this.editandoZona = null;
        alert('✅ Zona actualizada exitosamente');
      },
      error: (err: any) => {
        console.error('Error al actualizar zona:', err);
        alert('❌ Error al actualizar zona');
      }
    });
  }

  eliminarZona(id: number): void {
    if (!confirm('¿Estás seguro de eliminar esta zona?')) return;
    const zona = this.zonas.find((item) => item.id === id);
    const eliminar = this.authService.isOrganizer() && zona?.eventoId
      ? this.boletosService.eliminarZonaEvento(zona.eventoId, id)
      : this.boletosService.eliminarZona(id);
    eliminar.subscribe({
      next: () => {
        this.cargarZonas();
        alert('✅ Zona eliminada');
      },
      error: (err: any) => {
        console.error('Error al eliminar zona:', err);
        alert('❌ Error al eliminar zona');
      }
    });
  }

  cancelarEdicionZona(): void {
    this.editandoZona = null;
  }

  resetFormularioZona(): void {
    this.nuevaZona = {
      estadioId: 1,
      nombre: '',
      precio: 0,
      aforoMaximo: 0,
      aforoActual: 0,
      requiereAsiento: false
    };
  }

  cerrarSesion(): void {
    this.authService.logout();
  }

  getNombreEstadio(estadioId: number): string {
    const estadio = this.estadios.find(e => e.id === estadioId);
    return estadio ? estadio.nombre : `ID: ${estadioId}`;
  }
}
