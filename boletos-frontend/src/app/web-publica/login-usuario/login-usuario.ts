import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { ActivatedRoute, Router } from '@angular/router';
import { BoletosService } from '../../shared/services/boletos';
import { AuthService } from '../../shared/services/auth.service';

@Component({
  selector: 'app-login-usuario',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './login-usuario.html',
  styleUrl: './login-usuario.css'
})
export class LoginUsuarioComponent implements OnInit {

  error: string = '';
  cargando: boolean = false;
  private codigoProcesado: boolean = false;

  constructor(
    private boletosService: BoletosService,
    private authService: AuthService,
    private route: ActivatedRoute,
    private router: Router,
    private cd: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    // Si ya está autenticado y no viene código nuevo, llevarlo directo a eventos
    if (this.authService.isUsuarioPublico() && !window.location.search.includes('code=')) {
      this.router.navigate(['/eventos'], { replaceUrl: true });
      return;
    }

    // Verificar si hay un código de Google en la URL
    this.route.queryParams.subscribe(params => {
      const code = params['code'];
      if (code && !this.codigoProcesado) {
        this.codigoProcesado = true;
        // Limpiar inmediatamente el código de la URL para que no se reenvíe al recargar o pulsar Atrás
        try {
          window.history.replaceState({}, document.title, window.location.pathname);
        } catch (_) {}
        this.procesarCallbackGoogle(code);
      }
    });
  }

  loginConGoogle(): void {
    this.error = '';
    this.cargando = true;
    this.codigoProcesado = false;

    const clientId = '430698893903-1q62bt47cgvtiebrjhh5hbkordnk08vf.apps.googleusercontent.com';
    const redirectUri = 'http://localhost:4200/login-usuario';
    const scope = 'openid email profile';
    const responseType = 'code';
    const state = 'google-login';

    const googleUrl = `https://accounts.google.com/o/oauth2/v2/auth?` +
      `client_id=${clientId}&` +
      `redirect_uri=${encodeURIComponent(redirectUri)}&` +
      `response_type=${responseType}&` +
      `scope=${encodeURIComponent(scope)}&` +
      `state=${state}`;

    // Redirigir a Google (no popup, para que el callback funcione mejor)
    window.location.href = googleUrl;
  }

  // Recibir el código de Google desde la URL
  procesarCallbackGoogle(code: string): void {
    this.cargando = true;
    this.cd.markForCheck();
    this.boletosService.googleCallback(code).subscribe({
      next: (response: any) => {
        this.cargando = false;
        // Guardar como usuario público de Google (foto + nombre en navbar y token para endpoints)
        this.authService.loginGoogle({
          nombre:    response.nombre    || response.username || '',
          correo:    response.email     || '',
          foto_url:  response.foto_url  || '',
          google_id: response.username  || '',
          token:     response.token     || ''
        });
        // Navegar de vuelta a la página de inicio reemplazando la URL en el historial
        this.router.navigate(['/eventos'], { replaceUrl: true });
        this.cd.markForCheck();
      },
      error: (err: any) => {
        this.cargando = false;
        this.error = 'Error al autenticar con Google. Intenta de nuevo.';
        console.error('Error Google OAuth:', err);
        this.cd.markForCheck();
      }
    });
  }
}
