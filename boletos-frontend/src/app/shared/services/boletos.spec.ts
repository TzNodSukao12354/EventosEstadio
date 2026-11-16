import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { BoletosService } from './boletos';

describe('BoletosService', () => {
  let service: BoletosService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(BoletosService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('creates the ticket with the selected seat in a single request', () => {
    const ticket = {
      eventoId: 7,
      zonaId: 3,
      fila: 'B',
      columna: 5,
      documentoUsuario: '12345678'
    };

    service.comprarEntradaConAsiento(ticket).subscribe();

    const request = httpTesting.expectOne('http://localhost:8080/entradas');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(ticket);
    request.flush('OK: entrada comprada correctamente');
  });
});
