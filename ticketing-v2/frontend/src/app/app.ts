import { HttpErrorResponse } from '@angular/common/http';
import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from './auth.service';
import { CatalogService, EventCategory, TicketEvent, Venue, VenueZone } from './catalog.service';

@Component({
  selector: 'app-root',
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  username = '';
  password = '';
  error = '';
  loading = false;
  account: { username: string; role: string } | null;
  venues: Venue[] = [];
  events: TicketEvent[] = [];
  publicEvents: TicketEvent[] = [];
  catalogError = '';
  catalogSuccess = '';
  catalogLoading = false;
  managementStep = 1;
  selectedVenueId: number | null = null;
  selectedEventId: number | null = null;

  venueForm = { name: '', address: '', city: '', type: '', capacity: null as number | null };
  venueZoneForm = { name: '', color: '#176B58', capacity: null as number | null };
  eventForm = {
    title: '',
    description: '',
    startsAt: '',
    category: 'CONCERT' as EventCategory,
    venueId: null as number | null
  };
  eventZoneForm = { venueZoneId: null as number | null, price: null as number | null, capacity: null as number | null };

  constructor(
    private readonly authService: AuthService,
    private readonly catalogService: CatalogService,
    private readonly changeDetector: ChangeDetectorRef
  ) {
    this.account = this.authService.currentAccount();
    this.loadPublicEvents();
    if (this.isManager) this.loadManagementData();
  }

  get isManager(): boolean {
    return this.account?.role === 'ADMIN' || this.account?.role === 'ORGANIZER';
  }

  get availableZones(): VenueZone[] {
    const event = this.events.find(item => item.id === this.selectedEventId);
    if (!event || event.status !== 'DRAFT') return [];
    const assignedZoneIds = new Set(event.zones.map(zone => zone.venueZoneId));
    return (this.venues.find(venue => venue.id === event.venueId)?.zones ?? [])
      .filter(zone => !assignedZoneIds.has(zone.id));
  }

  get selectedVenue(): Venue | null {
    return this.venues.find(venue => venue.id === this.selectedVenueId) ?? null;
  }

  get selectedVenueRemainingCapacity(): number {
    if (!this.selectedVenue) return 0;
    const assigned = this.selectedVenue.zones.reduce((total, zone) => total + zone.capacity, 0);
    return Math.max(0, this.selectedVenue.capacity - assigned);
  }

  get selectedEvent(): TicketEvent | null {
    return this.events.find(event => event.id === this.selectedEventId) ?? null;
  }

  get selectedEventVenue(): Venue | null {
    return this.venues.find(venue => venue.id === this.selectedEvent?.venueId) ?? null;
  }

  get selectedEventZoneCapacity(): number {
    const zone = this.availableZones.find(item => item.id === this.eventZoneForm.venueZoneId);
    return zone?.capacity ?? 0;
  }

  venueZoneCapacity(venueZoneId: number): number {
    return this.selectedEventVenue?.zones.find(zone => zone.id === venueZoneId)?.capacity ?? 0;
  }

  get draftEvents(): TicketEvent[] {
    return this.events.filter(event => event.status === 'DRAFT');
  }

  totalCapacity(event: TicketEvent): number {
    return event.zones.reduce((total, zone) => total + zone.capacity, 0);
  }

  continueManagement(): void {
    if (this.managementStep === 1) {
      if (!this.selectedVenue) {
        this.setErrorMessage('Crea o selecciona un recinto para continuar.');
        return;
      }
      if (!this.selectedVenue.zones.length) {
        this.setErrorMessage('Agrega al menos una zona física al recinto para continuar.');
        return;
      }
    } else if (this.managementStep === 2 && !this.draftEvents.length) {
      this.setErrorMessage('Guarda un evento como borrador antes de continuar.');
      return;
    } else if (this.managementStep === 3 && !this.selectedEvent?.zones.length) {
      this.setErrorMessage('Asigna al menos una zona con precio y aforo para continuar.');
      return;
    }

    this.catalogError = '';
    this.catalogSuccess = '';
    this.managementStep = Math.min(4, this.managementStep + 1);
  }

  previousManagementStep(): void {
    this.catalogError = '';
    this.catalogSuccess = '';
    this.managementStep = Math.max(1, this.managementStep - 1);
  }

  selectEventVenueZone(venueZoneId: number | null): void {
    this.eventZoneForm.venueZoneId = venueZoneId;
    const zone = this.availableZones.find(item => item.id === venueZoneId);
    this.eventZoneForm.capacity = zone?.capacity ?? null;
  }

  selectDraftEvent(eventId: number | null): void {
    this.selectedEventId = eventId;
    this.eventZoneForm = { venueZoneId: null, price: null, capacity: null };
  }

  editDraftEvent(event: TicketEvent): void {
    if (event.status !== 'DRAFT') return;
    this.selectedEventId = event.id;
    this.eventZoneForm = { venueZoneId: null, price: null, capacity: null };
    this.managementStep = 3;
    this.catalogError = '';
  }

  login(): void {
    this.error = '';
    this.loading = true;
    this.authService.login(this.username.trim(), this.password).subscribe({
      next: (account) => {
        this.account = account;
        this.password = '';
        this.loading = false;
        if (this.isManager) this.loadManagementData();
        this.changeDetector.markForCheck();
      },
      error: (error: HttpErrorResponse) => {
        this.loading = false;
        if (error.status === 401) {
          this.error = 'Usuario o contraseña incorrectos.';
        } else if (error.status === 0) {
          this.error = 'No se pudo contactar al backend. Revisa que Spring Boot esté iniciado en el puerto 8081.';
        } else {
          this.error = `El backend respondió con error ${error.status}. Revisa la consola del servidor.`;
        }
        this.changeDetector.markForCheck();
      }
    });
  }

  logout(): void {
    this.authService.logout();
    this.account = null;
    this.username = '';
    this.password = '';
    this.error = '';
  }

  loadPublicEvents(): void {
    this.catalogService.publicEvents().subscribe({
      next: events => {
        this.publicEvents = events;
        this.changeDetector.markForCheck();
      },
      error: error => {
        this.catalogError = this.errorMessage(error);
        this.changeDetector.markForCheck();
      }
    });
  }

  loadManagementData(): void {
    this.catalogLoading = true;
    this.catalogError = '';
    this.catalogService.venues().subscribe({
      next: venues => {
        this.venues = venues;
        if (this.selectedVenueId === null && venues.length) this.selectedVenueId = venues[0].id;
        this.changeDetector.markForCheck();
      },
      error: error => {
        this.catalogError = this.errorMessage(error);
        this.changeDetector.markForCheck();
      }
    });
    this.catalogService.adminEvents().subscribe({
      next: events => {
        this.events = events;
        if (!events.some(event => event.id === this.selectedEventId && event.status === 'DRAFT')) {
          this.selectedEventId = events.find(event => event.status === 'DRAFT')?.id ?? null;
        }
        this.catalogLoading = false;
        this.changeDetector.markForCheck();
      },
      error: error => {
        this.catalogError = this.errorMessage(error);
        this.catalogLoading = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  createVenue(): void {
    const capacity = Number(this.venueForm.capacity);
    this.catalogService.createVenue({ ...this.venueForm, capacity }).subscribe({
      next: venue => {
        this.venues = [...this.venues, venue].sort((a, b) => a.name.localeCompare(b.name));
        this.selectedVenueId = venue.id;
        this.venueForm = { name: '', address: '', city: '', type: '', capacity: null };
        this.showSuccess('Recinto creado.');
      },
      error: error => this.showError(error)
    });
  }

  addVenueZone(): void {
    if (this.selectedVenueId === null) return;
    const capacity = Number(this.venueZoneForm.capacity);
    if (capacity > this.selectedVenueRemainingCapacity) {
      this.setErrorMessage(`La zona supera el aforo disponible del recinto (${this.selectedVenueRemainingCapacity}).`);
      return;
    }
    this.catalogService.addVenueZone(this.selectedVenueId, { ...this.venueZoneForm, capacity }).subscribe({
      next: venue => {
        this.replaceVenue(venue);
        this.venueZoneForm = { name: '', color: '#176B58', capacity: null };
        this.showSuccess('Zona física agregada al recinto.');
      },
      error: error => this.showError(error)
    });
  }

  createEvent(): void {
    if (this.eventForm.venueId === null) return;
    this.catalogService.createEvent({
      ...this.eventForm,
      venueId: this.eventForm.venueId,
      startsAt: this.eventForm.startsAt
    }).subscribe({
      next: event => {
        this.events = [...this.events, event].sort((a, b) => a.startsAt.localeCompare(b.startsAt));
        this.selectedEventId = event.id;
        this.eventZoneForm = { venueZoneId: null, price: null, capacity: null };
        this.eventForm = {
          title: '',
          description: '',
          startsAt: '',
          category: 'CONCERT',
          venueId: this.eventForm.venueId
        };
        this.managementStep = 3;
        this.showSuccess('Evento creado como borrador. Configura sus zonas y publícalo.');
      },
      error: error => this.showError(error)
    });
  }

  addEventZone(): void {
    if (this.selectedEventId === null || this.eventZoneForm.venueZoneId === null) return;
    if (this.eventZoneForm.price === null || Number(this.eventZoneForm.price) < 0) {
      this.setErrorMessage('Ingresa un precio igual o mayor que cero para la zona.');
      return;
    }
    if (this.eventZoneForm.capacity === null || Number(this.eventZoneForm.capacity) < 1) {
      this.setErrorMessage('Ingresa un aforo mayor que cero para la zona.');
      return;
    }
    if (Number(this.eventZoneForm.capacity) > this.selectedEventZoneCapacity) {
      this.setErrorMessage(`El aforo de la zona no puede superar su capacidad física (${this.selectedEventZoneCapacity}).`);
      return;
    }
    this.catalogService.addEventZone(this.selectedEventId, {
      venueZoneId: this.eventZoneForm.venueZoneId,
      price: Number(this.eventZoneForm.price),
      capacity: this.eventZoneForm.capacity === null ? null : Number(this.eventZoneForm.capacity)
    }).subscribe({
      next: event => {
        this.replaceEvent(event);
        this.eventZoneForm = { venueZoneId: null, price: null, capacity: null };
        this.showSuccess('Zona y precio agregados al evento.');
      },
      error: error => this.showError(error)
    });
  }

  updateEventZone(event: TicketEvent, zone: TicketEvent['zones'][number]): void {
    const price = Number(zone.draftPrice ?? zone.price);
    const capacity = Number(zone.draftCapacity ?? zone.capacity);
    this.catalogService.updateEventZone(event.id, zone.id, { price, capacity }).subscribe({
      next: updated => {
        this.replaceEvent(updated);
        this.showSuccess('Precio y aforo de la zona actualizados.');
      },
      error: error => this.showError(error)
    });
  }

  deleteEventZone(event: TicketEvent, zone: TicketEvent['zones'][number]): void {
    this.catalogService.deleteEventZone(event.id, zone.id).subscribe({
      next: updated => {
        this.replaceEvent(updated);
        this.showSuccess('Zona quitada del borrador.');
      },
      error: error => this.showError(error)
    });
  }

  publishEvent(event: TicketEvent): void {
    this.catalogService.publishEvent(event.id).subscribe({
      next: updated => {
        this.replaceEvent(updated);
        this.showSuccess('Evento publicado y visible en el catálogo.');
        this.loadPublicEvents();
      },
      error: error => this.showError(error)
    });
  }

  get roleLabel(): string {
    switch (this.account?.role) {
      case 'ADMIN': return 'Administrador';
      case 'ORGANIZER': return 'Organizador';
      case 'SCANNER': return 'Personal de acceso';
      case 'BUYER': return 'Comprador';
      default: return '';
    }
  }

  private replaceVenue(updated: Venue): void {
    this.venues = this.venues.map(venue => venue.id === updated.id ? updated : venue);
  }

  private replaceEvent(updated: TicketEvent): void {
    this.events = this.events.map(event => event.id === updated.id ? updated : event);
  }

  private showSuccess(message: string): void {
    this.catalogError = '';
    this.catalogSuccess = message;
    this.changeDetector.markForCheck();
  }

  private setErrorMessage(message: string): void {
    this.catalogSuccess = '';
    this.catalogError = message;
    this.changeDetector.markForCheck();
  }

  private showError(error: unknown): void {
    this.catalogSuccess = '';
    this.catalogError = this.errorMessage(error);
    this.changeDetector.markForCheck();
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse && error.status === 0) {
      return 'No se pudo contactar al servidor. Verifica que el backend siga activo.';
    }
    if (error instanceof HttpErrorResponse && error.status === 403) {
      return 'Tu cuenta no tiene permiso para esta acción.';
    }
    if (error instanceof HttpErrorResponse && typeof error.error?.detail === 'string') {
      return error.error.detail;
    }
    if (error instanceof HttpErrorResponse && typeof error.error?.message === 'string') {
      return error.error.message;
    }
    return 'No se pudo completar la operación. Revisa los datos e inténtalo otra vez.';
  }
}
