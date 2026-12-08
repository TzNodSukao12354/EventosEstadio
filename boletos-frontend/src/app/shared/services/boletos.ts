import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

declare global {
  interface Window {
    __APP_CONFIG__?: { apiUrl?: string };
  }
}

@Injectable({
  providedIn: 'root',
})
export class BoletosService {
  private readonly apiUrl = this.resolverApiUrl();

  constructor(private http: HttpClient) {}

  private resolverApiUrl(): string {
    if (typeof window === 'undefined') {
      return environment.apiUrl;
    }

    const configuredUrl = window.__APP_CONFIG__?.apiUrl?.trim();
    if (configuredUrl) {
      return configuredUrl.replace(/\/+$/, '');
    }
    if (environment.production) {
      throw new Error('Configura apiUrl en public/runtime-config.js antes de publicar.');
    }
    return environment.apiUrl;
  }

  // Login
  login(username: string, password: string): Observable<any> {
    const body = { username, password };
    return this.http.post(`${this.apiUrl}/auth/login`, body);
  }

  // Google OAuth callback
  googleCallback(code: string): Observable<any> {
    return this.http.get(`${this.apiUrl}/auth/google/callback`, {
      params: { code }
    });
  }

  cambiarPassword(currentPassword: string, newPassword: string, confirmPassword: string): Observable<any> {
    return this.http.put(`${this.apiUrl}/auth/password`, {
      currentPassword,
      newPassword,
      confirmPassword
    });
  }

  listarUsuarios(): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/admin/usuarios`);
  }

  publicarEvento(eventoId: number): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/eventos/${eventoId}/publicar`, null);
  }

  obtenerZonasEvento(eventoId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/eventos/${eventoId}/zonas`);
  }

  crearZonaEvento(eventoId: number, zona: any): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/eventos/${eventoId}/zonas`, zona);
  }

  actualizarZonaEvento(eventoId: number, zonaId: number, zona: any): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/eventos/${eventoId}/zonas/${zonaId}`, zona);
  }

  eliminarZonaEvento(eventoId: number, zonaId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/eventos/${eventoId}/zonas/${zonaId}`);
  }

  crearUsuario(usuario: { username: string; password: string; rol: string }): Observable<any> {
    return this.http.post(`${this.apiUrl}/admin/usuarios`, usuario);
  }

  cambiarRolUsuario(usuarioId: number, rol: string): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/admin/usuarios/${usuarioId}/rol`, { rol });
  }

  obtenerAsignacionesUsuario(usuarioId: number): Observable<{ estadioIds: number[]; eventoIds: number[] }> {
    return this.http.get<{ estadioIds: number[]; eventoIds: number[] }>(
      `${this.apiUrl}/admin/usuarios/${usuarioId}/asignaciones`
    );
  }

  asignarEstadio(usuarioId: number, estadioId: number): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/admin/usuarios/${usuarioId}/estadios/${estadioId}`, null);
  }

  quitarEstadio(usuarioId: number, estadioId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/admin/usuarios/${usuarioId}/estadios/${estadioId}`);
  }

  asignarEvento(usuarioId: number, eventoId: number): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/admin/usuarios/${usuarioId}/eventos/${eventoId}`, null);
  }

  quitarEvento(usuarioId: number, eventoId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/admin/usuarios/${usuarioId}/eventos/${eventoId}`);
  }

  // Obtener eventos
  obtenerEventos(): Observable<any> {
    return this.http.get(`${this.apiUrl}/eventos`);
  }

  // Obtener zonas de un estadio
  obtenerZonas(estadioId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/estadios/${estadioId}/zonas`);
  }

  obtenerTodasLasZonas(): Observable<any> {
    return this.http.get(`${this.apiUrl}/zonas`);
  }

  // Comprar entrada (el interceptor agrega el token automáticamente)
  comprarEntrada(entrada: any): Observable<string> {
    return this.http.post(`${this.apiUrl}/entradas`, entrada, { responseType: 'text' });
  }

  // Comprar múltiples asientos/entradas en un solo pago (lote)
  comprarEntradasLote(payload: any): Observable<string> {
    return this.http.post(`${this.apiUrl}/entradas/lote`, payload, { responseType: 'text' });
  }

  // Obtener entradas del usuario
  obtenerEntradas(): Observable<any> {
    return this.http.get(`${this.apiUrl}/entradas`);
  }

  // Reportar pérdida
  reportarPerdida(id: number): Observable<any> {
    return this.http.put(`${this.apiUrl}/entradas/${id}/reportar-perdida`, null, { responseType: 'text' });
  }

  // Cancelar entrada
  cancelarEntrada(id: number): Observable<string> {
    return this.http.delete(`${this.apiUrl}/entradas/${id}`, { responseType: 'text' });
  }

  // ===== MÉTODOS DE ADMINISTRACIÓN =====

  // Obtener estadios
  obtenerEstadios(): Observable<any> {
    return this.http.get(`${this.apiUrl}/estadios`);
  }

  // Crear evento
  crearEvento(evento: any): Observable<any> {
    return this.http.post(`${this.apiUrl}/eventos`, evento);
  }

  // Actualizar evento
  actualizarEvento(id: number, evento: any): Observable<any> {
    return this.http.put(`${this.apiUrl}/eventos/${id}`, evento);
  }

  // Eliminar evento
  eliminarEvento(id: number): Observable<any> {
    return this.http.delete(`${this.apiUrl}/eventos/${id}`);
  }

  // Crear estadio
  crearEstadio(estadio: any): Observable<any> {
    return this.http.post(`${this.apiUrl}/estadios`, estadio);
  }

  // Actualizar estadio
  actualizarEstadio(id: number, estadio: any): Observable<any> {
    return this.http.put(`${this.apiUrl}/estadios/${id}`, estadio);
  }

  // Eliminar estadio
  eliminarEstadio(id: number): Observable<any> {
    return this.http.delete(`${this.apiUrl}/estadios/${id}`);
  }

  // Crear zona
  crearZona(zona: any): Observable<any> {
    return this.http.post(`${this.apiUrl}/zonas`, zona);
  }

  // Actualizar zona
  actualizarZona(id: number, zona: any): Observable<any> {
    return this.http.put(`${this.apiUrl}/zonas/${id}`, zona);
  }

  // Eliminar zona
  eliminarZona(id: number): Observable<any> {
    return this.http.delete(`${this.apiUrl}/zonas/${id}`);
  }

  // Comprar entrada con asiento específico
  comprarEntradaConAsiento(entrada: any): Observable<string> {
    return this.comprarEntrada(entrada);
  }

  // Validar ticket por token QR (usado por el scanner de control de acceso)
  validarTicket(token: string): Observable<any> {
    return this.http.post(`${this.apiUrl}/api/validar-ticket/${token}`, {});
  }

  // Marcar entrada como usada después de validar
  marcarEntradaUsada(id: number): Observable<string> {
    return this.http.put(`${this.apiUrl}/entradas/${id}/marcar-usada`, null, { responseType: 'text' });
  }

  // Reporte de ventas de un evento (para organizadores)
  obtenerReporteVentas(eventoId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/eventos/${eventoId}/reporte-ventas`);
  }

  // Listar organizadores pendientes de aprobación
  listarOrganizadoresPendientes(): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/admin/usuarios/pendientes`);
  }

  // Aprobar un organizador pendiente
  aprobarOrganizador(usuarioId: number): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/admin/usuarios/${usuarioId}/aprobar`, null);
  }
}
