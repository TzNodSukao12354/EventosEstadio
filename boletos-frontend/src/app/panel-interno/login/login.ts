import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { BoletosService } from '../../shared/services/boletos';
import { AuthService } from '../../shared/services/auth.service';
import { timeout } from 'rxjs/operators';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class LoginComponent implements OnInit {
  username: string = '';
  password: string = '';
  error: string = '';
  cargando: boolean = false;
  showPassword: boolean = false;

  constructor(
    private boletosService: BoletosService,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    if (typeof localStorage !== 'undefined') {
      localStorage.removeItem('token');
      localStorage.removeItem('username');
      localStorage.removeItem('role');
    }
  }

  togglePassword(): void {
    this.showPassword = !this.showPassword;
  }

  iniciarSesion(): void {
    this.error = '';
    this.cargando = true;

    const user = this.username ? this.username.trim() : '';
    const pass = this.password ? this.password.trim() : '';

    if (!user || !pass) {
      this.error = 'Por favor ingresa usuario y contraseña.';
      this.cargando = false;
      return;
    }

    this.boletosService.login(user, pass).pipe(
      timeout(15000)
    ).subscribe({
      next: (response: any) => {
        this.cargando = false;
        this.authService.login(response.token, response.username, response.role);
      },
      error: (err: any) => {
        this.cargando = false;
        if (err.status === 401) {
          this.error = 'Usuario o contraseña incorrectos.';
        } else if (err.name === 'TimeoutError' || err.code === 'TIMEOUT') {
          this.error = 'La petición tardó demasiado (15s). Verifica que el backend esté corriendo en http://localhost:8080.';
        } else {
          this.error = 'Error al conectar con el servidor.';
        }
      }
    });
  }
}
