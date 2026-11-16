import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { map, Observable, tap } from 'rxjs';

interface LoginResponse {
  token: string;
  username: string;
  role: string;
}

declare global {
  interface Window {
    __TICKETING_CONFIG__?: { apiUrl?: string };
  }
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly apiUrl = this.resolveApiUrl();

  constructor(private readonly http: HttpClient) {}

  login(username: string, password: string): Observable<{ username: string; role: string }> {
    return this.http.post<LoginResponse>(`${this.apiUrl}/api/auth/login`, { username, password }).pipe(
      tap((response) => {
        sessionStorage.setItem('ticketing.v2.token', response.token);
        sessionStorage.setItem('ticketing.v2.username', response.username);
        sessionStorage.setItem('ticketing.v2.role', response.role);
      }),
      map(({ username, role }) => ({ username, role }))
    );
  }

  currentAccount(): { username: string; role: string } | null {
    if (typeof sessionStorage === 'undefined') return null;
    const username = sessionStorage.getItem('ticketing.v2.username');
    const role = sessionStorage.getItem('ticketing.v2.role');
    return username && role ? { username, role } : null;
  }

  logout(): void {
    sessionStorage.removeItem('ticketing.v2.token');
    sessionStorage.removeItem('ticketing.v2.username');
    sessionStorage.removeItem('ticketing.v2.role');
  }

  private resolveApiUrl(): string {
    const configured = typeof window !== 'undefined'
      ? window.__TICKETING_CONFIG__?.apiUrl?.trim()
      : '';
    return (configured || 'http://localhost:8081').replace(/\/+$/, '');
  }
}
