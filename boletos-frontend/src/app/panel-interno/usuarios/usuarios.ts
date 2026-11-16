import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { BoletosService } from '../../shared/services/boletos';
import { AuthService } from '../../shared/services/auth.service';

interface Usuario {
  id: number;
  username: string;
  rol: string;
  enabled: boolean;
  email: string | null;
  fotoUrl: string | null;
}

@Component({
  selector: 'app-usuarios',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './usuarios.html',
  styleUrl: './usuarios.css'
})
export class UsuariosComponent implements OnInit {
  usuarios: Usuario[] = [];
  filtroBusqueda = '';
  filtroRol: string = 'TODOS';
  error = '';

  constructor(
    private boletosService: BoletosService,
    public authService: AuthService
  ) {}

  ngOnInit(): void {
    this.cargarUsuarios();
  }

  cargarUsuarios(): void {
    this.boletosService.listarUsuarios().subscribe({
      next: (usuarios: Usuario[]) => {
        this.usuarios = usuarios;
      },
      error: () => this.error = 'No se pudo cargar la lista de usuarios.'
    });
  }

  get usuariosFiltrados(): Usuario[] {
    return this.usuarios.filter(usuario => {
      const coincideBusqueda = this.filtroBusqueda === '' ||
        usuario.username.toLowerCase().includes(this.filtroBusqueda.toLowerCase()) ||
        (usuario.email && usuario.email.toLowerCase().includes(this.filtroBusqueda.toLowerCase()));

      const coincideRol = this.filtroRol === 'TODOS' || usuario.rol === this.filtroRol;

      return coincideBusqueda && coincideRol;
    });
  }

  getAvatarUrl(fotoUrl: string | null, username: string): string {
    if (fotoUrl) {
      return fotoUrl;
    }
    return `https://ui-avatars.com/api/?name=${encodeURIComponent(username)}&background=0d6efd&color=fff&size=80`;
  }

  getInicial(username: string): string {
    return username.charAt(0).toUpperCase();
  }

  getRolLabel(rol: string): string {
    switch (rol) {
      case 'ADMIN': return 'Administrador';
      case 'ORGANIZADOR': return 'Organizador';
      case 'GESTOR_ESTADIO': return 'Gestor de Estadio';
      case 'CONTROL_ACCESO': return 'Control de Acceso';
      case 'USER': return 'Usuario';
      default: return rol;
    }
  }

  getRolBadgeClass(rol: string): string {
    switch (rol) {
      case 'ADMIN': return 'bg-danger';
      case 'ORGANIZADOR': return 'bg-primary';
      case 'GESTOR_ESTADIO': return 'bg-success';
      case 'CONTROL_ACCESO': return 'bg-warning text-dark';
      case 'USER': return 'bg-secondary';
      default: return 'bg-secondary';
    }
  }
}
