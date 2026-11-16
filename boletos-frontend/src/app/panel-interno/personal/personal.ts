import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { forkJoin } from 'rxjs';
import { BoletosService } from '\.\./\.\./shared/services/boletos';
import { AuthService } from '\.\./\.\./shared/services/auth.service';

interface UsuarioPersonal {
  id: number;
  username: string;
  rol: string;
  enabled: boolean;
  nombreOrganizacion: string | null;
}

interface AsignacionesUsuario {
  estadioIds: number[];
  eventoIds: number[];
}

@Component({
  selector: 'app-personal',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './personal.html',
  styleUrl: './personal.css'
})
export class PersonalComponent implements OnInit {
  usuarios: UsuarioPersonal[] = [];
  organizadoresPendientes: UsuarioPersonal[] = [];
  estadios: any[] = [];
  eventos: any[] = [];
  usuarioSeleccionadoId: number | null = null;
  asignaciones: AsignacionesUsuario = { estadioIds: [], eventoIds: [] };
  nuevoUsuario = { username: '', password: '', rol: 'GESTOR_ESTADIO' };
  estadioSeleccionadoId: number | null = null;
  eventoSeleccionadoId: number | null = null;
  mensaje = '';
  error = '';

  constructor(
    private boletosService: BoletosService,
    public authService: AuthService
  ) {}

  ngOnInit(): void {
    this.cargarDatos();
  }

  cargarDatos(): void {
    forkJoin({
      usuarios: this.boletosService.listarUsuarios(),
      pendientes: this.boletosService.listarOrganizadoresPendientes(),
      estadios: this.boletosService.obtenerEstadios(),
      eventos: this.boletosService.obtenerEventos()
    }).subscribe({
      next: ({ usuarios, pendientes, estadios, eventos }) => {
        this.usuarios = usuarios;
        this.organizadoresPendientes = pendientes;
        this.estadios = estadios;
        this.eventos = eventos;
      },
      error: () => this.error = 'No se pudo cargar el personal. Verifica tu sesión de administrador.'
    });
  }

  aprobarOrganizador(usuario: UsuarioPersonal): void {
    this.limpiarMensajes();
    this.boletosService.aprobarOrganizador(usuario.id).subscribe({
      next: () => {
        usuario.enabled = true;
        this.organizadoresPendientes = this.organizadoresPendientes
          .filter((pendiente) => pendiente.id !== usuario.id);
        this.mensaje = `La organización ${usuario.nombreOrganizacion ?? usuario.username} fue aprobada. Asígnale sus estadios antes de que cree eventos.`;
      },
      error: (response: any) => this.error = response.error?.error ?? 'No se pudo aprobar la organización.'
    });
  }

  cargarAsignaciones(): void {
    this.limpiarMensajes();
    if (this.usuarioSeleccionadoId === null) {
      this.asignaciones = { estadioIds: [], eventoIds: [] };
      return;
    }
    this.boletosService.obtenerAsignacionesUsuario(this.usuarioSeleccionadoId).subscribe({
      next: (asignaciones) => this.asignaciones = asignaciones,
      error: () => this.error = 'No se pudieron cargar las asignaciones del usuario.'
    });
  }

  crearUsuario(): void {
    this.limpiarMensajes();
    this.boletosService.crearUsuario(this.nuevoUsuario).subscribe({
      next: (usuario: UsuarioPersonal) => {
        this.usuarios = [...this.usuarios, usuario];
        this.usuarioSeleccionadoId = usuario.id;
        this.nuevoUsuario = { username: '', password: '', rol: 'GESTOR_ESTADIO' };
        this.asignaciones = { estadioIds: [], eventoIds: [] };
        this.mensaje = 'Cuenta creada. Entrega la contraseña inicial de forma segura al trabajador.';
      },
      error: (response) => this.error = response.error?.error ?? 'No se pudo crear la cuenta.'
    });
  }

  cambiarRol(usuario: UsuarioPersonal, rol: string): void {
    this.limpiarMensajes();
    this.boletosService.cambiarRolUsuario(usuario.id, rol).subscribe({
      next: () => {
        usuario.rol = rol;
        this.cargarAsignaciones();
        this.mensaje = 'Rol actualizado. El usuario deberá iniciar sesión nuevamente.';
      },
      error: (response) => this.error = response.error?.error ?? 'No se pudo cambiar el rol.'
    });
  }

  asignarEstadio(): void {
    if (this.usuarioSeleccionadoId === null || this.estadioSeleccionadoId === null) return;
    this.boletosService.asignarEstadio(this.usuarioSeleccionadoId, this.estadioSeleccionadoId)
      .subscribe({
        next: () => {
          this.cargarAsignaciones();
          this.mensaje = 'Estadio asignado al gestor.';
        },
        error: (response) => this.error = response.error?.error ?? 'No se pudo asignar el estadio.'
      });
  }

  quitarEstadio(estadioId: number): void {
    if (this.usuarioSeleccionadoId === null) return;
    this.boletosService.quitarEstadio(this.usuarioSeleccionadoId, estadioId).subscribe({
      next: () => this.cargarAsignaciones(),
      error: () => this.error = 'No se pudo retirar la asignación del estadio.'
    });
  }

  asignarEvento(): void {
    if (this.usuarioSeleccionadoId === null || this.eventoSeleccionadoId === null) return;
    this.boletosService.asignarEvento(this.usuarioSeleccionadoId, this.eventoSeleccionadoId)
      .subscribe({
        next: () => {
          this.cargarAsignaciones();
          this.mensaje = 'Evento asignado al personal de acceso.';
        },
        error: (response) => this.error = response.error?.error ?? 'No se pudo asignar el evento.'
      });
  }

  quitarEvento(eventoId: number): void {
    if (this.usuarioSeleccionadoId === null) return;
    this.boletosService.quitarEvento(this.usuarioSeleccionadoId, eventoId).subscribe({
      next: () => this.cargarAsignaciones(),
      error: () => this.error = 'No se pudo retirar la asignación del evento.'
    });
  }

  get nombreUsuarioSeleccionado(): string {
    return this.usuarios.find((usuario) => usuario.id === this.usuarioSeleccionadoId)?.username ?? '';
  }

  get usuarioEsGestor(): boolean {
    const rol = this.usuarios.find((usuario) => usuario.id === this.usuarioSeleccionadoId)?.rol;
    return rol === 'GESTOR_ESTADIO' || rol === 'ORGANIZADOR';
  }

  get usuarioEsControlAcceso(): boolean {
    return this.usuarios.find((usuario) => usuario.id === this.usuarioSeleccionadoId)?.rol
      === 'CONTROL_ACCESO';
  }

  estadioNombre(id: number): string {
    return this.estadios.find((estadio) => estadio.id === id)?.nombre ?? `Estadio #${id}`;
  }

  eventoNombre(id: number): string {
    return this.eventos.find((evento) => evento.id === id)?.nombreEvento ?? `Evento #${id}`;
  }

  private limpiarMensajes(): void {
    this.mensaje = '';
    this.error = '';
  }
}
