import { Component, OnInit, OnDestroy, ElementRef, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { BoletosService } from '\.\./\.\./shared/services/boletos';
import { Html5QrcodeScanner } from 'html5-qrcode';

@Component({
  selector: 'app-scanner',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './scanner.html',
  styleUrl: './scanner.css'
})
export class ScannerComponent implements OnInit, OnDestroy {
  token: string = '';
  resultado: any = null;
  error: string = '';
  cargando: boolean = false;
  historial: any[] = [];
  usarCamara: boolean = false;
  scanner: Html5QrcodeScanner | null = null;
  @ViewChild('scannerContainer', { static: false }) scannerContainer: ElementRef<HTMLDivElement> | null = null;

  constructor(private boletosService: BoletosService) {}

  ngOnInit(): void {
    // Inicializar el escáner de cámara si se solicita
  }

  ngOnDestroy(): void {
    this.detenerCamara();
  }

  activarCamara(): void {
    this.usarCamara = true;
    this.error = '';

    // Esperar a que el DOM se actualice
    setTimeout(() => {
      if (this.scannerContainer && !this.scanner) {
        this.scanner = new Html5QrcodeScanner(
          'scanner-region',
          {
            fps: 10,
            qrbox: { width: 250, height: 250 },
            aspectRatio: 1.0,
            rememberLastUsedCamera: true,
            showTorchButtonIfSupported: true
          },
          false
        );
        this.scanner.render(
          (decodedText: string) => {
            // QR escaneado exitosamente
            this.token = decodedText.trim();
            this.detenerCamara();
            this.validar();
          },
          (errorMessage: string) => {
            // Error de escaneo - ignorar, el escáner sigue intentando
          }
        );
      }
    }, 100);
  }

  detenerCamara(): void {
    if (this.scanner) {
      try {
        this.scanner.clear().catch(() => {});
      } catch (e) {
        // Ignorar errores al limpiar
      }
      this.scanner = null;
    }
    this.usarCamara = false;
  }

  alternarCamara(): void {
    if (this.usarCamara) {
      this.detenerCamara();
    } else {
      this.activarCamara();
    }
  }

  validar(): void {
    if (!this.token.trim()) {
      this.error = 'Ingresa el token de la entrada para validar.';
      return;
    }

    this.cargando = true;
    this.error = '';
    this.resultado = null;

    this.boletosService.validarTicket(this.token.trim()).subscribe({
      next: (resp: any) => {
        this.cargando = false;
        this.resultado = resp;

        if (resp.exito === true) {
          // Entrada válida: marcar como usada
          this.marcarUsada(resp.id);
        } else {
          // Agregar al historial
          this.historial.unshift({
            token: this.token.trim(),
            mensaje: resp.mensaje,
            estado: resp.estado || 'N/A',
            hora: new Date().toLocaleTimeString()
          });
          if (this.historial.length > 20) this.historial.pop();
        }
      },
      error: (err: any) => {
        this.cargando = false;
        this.error = 'Error al validar el token. Verifica tu conexión e intenta de nuevo.';
        console.error(err);
      }
    });
  }

  marcarUsada(entradaId: number): void {
    this.boletosService.marcarEntradaUsada(entradaId).subscribe({
      next: (resp: string) => {
        if (resp.startsWith('ERROR:')) {
          this.error = resp.replace(/^ERROR:\s*/, '');
          this.resultado = null;
        } else {
          this.resultado = {
            exito: true,
            mensaje: resp,
            estado: 'USADA'
          };
          this.historial.unshift({
            token: this.token.trim(),
            mensaje: 'Entrada marcada como USADA',
            estado: 'USADA',
            hora: new Date().toLocaleTimeString()
          });
        }
        if (this.historial.length > 20) this.historial.pop();
        this.token = '';
      },
      error: (err: any) => {
        this.error = 'Error al marcar la entrada como usada.';
        console.error(err);
      }
    });
  }

  limpiar(): void {
    this.token = '';
    this.resultado = null;
    this.error = '';
    this.historial = [];
  }
}
