import { Injectable, Inject, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { Router } from '@angular/router';

@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private platformId: Object;
  private router: Router;

  constructor(router: Router, @Inject(PLATFORM_ID) platformId: Object) {
    this.router = router;
    this.platformId = platformId;
  }

  private getStorage(): Storage | null {
    return isPlatformBrowser(this.platformId) ? localStorage : null;
  }

  // Iniciar sesión ADMIN y guardar token + usuario
  login(token: string, username: string, role: string): void {
    const storage = this.getStorage();
    if (storage) {
      storage.setItem('token', token);
      storage.setItem('username', username);
      storage.setItem('role', role);
    }
    this.router.navigate(['/admin']);
  }

  // Iniciar sesión USUARIO PÚBLICO (Google OAuth)
  loginGoogle(usuario: { nombre: string; correo: string; foto_url: string; google_id: string; token?: string }): void {
    const storage = this.getStorage();
    if (storage) {
      storage.setItem('usuario_publico', JSON.stringify(usuario));
      if (usuario.token) {
        storage.setItem('token', usuario.token);
        storage.setItem('username', usuario.google_id);
        storage.setItem('role', 'USER');
      }
    }
  }

  // Obtener datos del usuario público logueado con Google
  getUsuarioPublico(): { nombre: string; correo: string; foto_url: string; google_id: string } | null {
    const storage = this.getStorage();
    if (!storage) return null;
    const raw = storage.getItem('usuario_publico');
    return raw ? JSON.parse(raw) : null;
  }

  // Verificar si hay un usuario público logueado con Google
  isUsuarioPublico(): boolean {
    return !!this.getUsuarioPublico();
  }

  // Cerrar sesión ADMIN y limpiar datos
  logout(): void {
    const storage = this.getStorage();
    if (storage) {
      storage.removeItem('token');
      storage.removeItem('username');
      storage.removeItem('role');
    }
    this.router.navigate(['/login']);
  }

  // Cerrar sesión USUARIO PÚBLICO (Google)
  logoutPublico(): void {
    const storage = this.getStorage();
    if (storage) {
      storage.removeItem('usuario_publico');
      storage.removeItem('token');
      storage.removeItem('username');
      storage.removeItem('role');
    }
  }

  // Verificar si el usuario está autenticado
  isAuthenticated(): boolean {
    const storage = this.getStorage();
    return storage ? !!storage.getItem('token') : false;
  }

  // Obtener el token almacenado
  getToken(): string | null {
    const storage = this.getStorage();
    return storage ? storage.getItem('token') : null;
  }

  // Obtener el nombre de usuario
  getUsername(): string | null {
    const storage = this.getStorage();
    return storage ? storage.getItem('username') : null;
  }

  // Obtener el rol del usuario
  getRole(): string | null {
    const storage = this.getStorage();
    return storage ? storage.getItem('role') : null;
  }

  // Verificar si el usuario es administrador
  isAdmin(): boolean {
    return this.getRole() === 'ADMIN';
  }

  isVenueManager(): boolean {
    return this.getRole() === 'GESTOR_ESTADIO';
  }

  isOrganizer(): boolean {
    return this.getRole() === 'ORGANIZADOR';
  }

  canManageStadiums(): boolean {
    return this.isAdmin() || this.isVenueManager() || this.isOrganizer();
  }
}
