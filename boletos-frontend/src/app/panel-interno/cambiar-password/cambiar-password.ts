import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { AuthService } from '\.\./\.\./shared/services/auth.service';
import { BoletosService } from '\.\./\.\./shared/services/boletos';

@Component({
  selector: 'app-cambiar-password',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './cambiar-password.html',
  styleUrl: './cambiar-password.css'
})
export class CambiarPasswordComponent {
  currentPassword = '';
  newPassword = '';
  confirmPassword = '';
  error = '';
  exito = '';
  cargando = false;

  constructor(
    public authService: AuthService,
    private boletosService: BoletosService
  ) {}

  cambiarPassword(): void {
    this.error = '';
    this.exito = '';

    if (this.newPassword.length < 12) {
      this.error = 'La nueva contraseña debe tener al menos 12 caracteres.';
      return;
    }
    if (this.newPassword !== this.confirmPassword) {
      this.error = 'La confirmación no coincide con la nueva contraseña.';
      return;
    }

    this.cargando = true;
    this.boletosService.cambiarPassword(this.currentPassword, this.newPassword, this.confirmPassword)
      .subscribe({
        next: () => {
          this.cargando = false;
          this.currentPassword = '';
          this.newPassword = '';
          this.confirmPassword = '';
          this.exito = 'Contraseña actualizada. Cierra sesión e inicia nuevamente con la nueva contraseña.';
        },
        error: (err) => {
          this.cargando = false;
          this.error = err.error?.error || 'No se pudo actualizar la contraseña. Inténtalo nuevamente.';
        }
      });
  }
}
