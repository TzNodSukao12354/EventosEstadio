import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '\.\./\.\./shared/services/auth.service';
import { BoletosService } from '\.\./\.\./shared/services/boletos';
import { ListaEventosComponent } from './lista-eventos';

describe('ListaEventosComponent', () => {
  let component: ListaEventosComponent;
  let fixture: ComponentFixture<ListaEventosComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ListaEventosComponent],
      providers: [
        provideRouter([]),
        { provide: BoletosService, useValue: { obtenerEventos: () => of([]) } },
        {
          provide: AuthService,
          useValue: { getUsername: () => '', isAdmin: () => false, canManageStadiums: () => false }
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ListaEventosComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
