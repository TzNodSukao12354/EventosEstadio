import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { of } from 'rxjs';
import { TestBed } from '@angular/core/testing';
import { App } from './app';
import { AuthService } from './auth.service';
import { CatalogService } from './catalog.service';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: AuthService,
          useValue: {
            currentAccount: () => null,
            login: () => of({ username: 'admin', role: 'ADMIN' }),
            logout: () => {}
          }
        },
        {
          provide: CatalogService,
          useValue: {
            publicEvents: () => of([]),
            venues: () => of([]),
            adminEvents: () => of([])
          }
        }
      ]
    }).compileComponents();
  });

  it('creates and renders the login screen', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    expect(fixture.componentInstance).toBeTruthy();
    expect((fixture.nativeElement as HTMLElement).querySelector('h1')?.textContent).toContain('Bienvenido');
  });

  it('shows the management panel when login succeeds without a page reload', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.autoDetectChanges();
    fixture.componentInstance.username = 'admin';
    fixture.componentInstance.password = 'test-password';

    fixture.componentInstance.login();
    await fixture.whenStable();
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Recintos y eventos');
  });

  it('requires a physical zone before continuing from the venue step', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    app.account = { username: 'admin', role: 'ADMIN' };
    app.venues = [{
      id: 1,
      name: 'Estadio de prueba',
      address: 'Av. Central 100',
      city: 'Lima',
      type: 'Estadio',
      capacity: 1000,
      zones: []
    }];
    app.selectedVenueId = 1;

    app.continueManagement();

    expect(app.managementStep).toBe(1);
    expect(app.catalogError).toContain('zona física');
  });

  it('requires an assigned zone before continuing to event publication', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    app.account = { username: 'admin', role: 'ADMIN' };
    app.events = [{
      id: 1,
      title: 'Evento de prueba',
      description: 'Descripción',
      startsAt: '2027-01-01T20:00:00',
      status: 'DRAFT',
      venueId: 1,
      venueName: 'Estadio de prueba',
      city: 'Lima',
      zones: []
    }];
    app.selectedEventId = 1;
    app.managementStep = 3;

    app.continueManagement();

    expect(app.managementStep).toBe(3);
    expect(app.catalogError).toContain('al menos una zona');
  });
});
