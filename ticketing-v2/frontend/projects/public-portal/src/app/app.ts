import { HttpErrorResponse } from '@angular/common/http';
import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EventCategory, TicketEvent, CatalogService } from '../../../../src/app/catalog.service';

declare global {
  interface Window {
    __TICKETING_CONFIG__?: { apiUrl?: string };
  }
}

type CategoryFilter = EventCategory | 'ALL';

@Component({
  selector: 'app-root',
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  events: TicketEvent[] = [];
  loading = true;
  loadError = '';
  searchText = '';
  categoryFilter: CategoryFilter = 'ALL';
  selectedEvent: TicketEvent | null = null;
  selectedZoneId: number | null = null;
  quantity = 1;
  buyer = { name: '', email: '', phone: '' };
  paymentMethod: 'YAPE' | 'PLIN' | 'CARD' = 'YAPE';
  checkoutNotice = '';

  readonly categories: { value: CategoryFilter; label: string }[] = [
    { value: 'ALL', label: 'Todos' },
    { value: 'CONCERT', label: 'Conciertos' },
    { value: 'PARTY', label: 'Fiestas' },
    { value: 'SPORT', label: 'Deportes' },
    { value: 'THEATRE', label: 'Teatro' },
    { value: 'FESTIVAL', label: 'Festivales' },
    { value: 'OTHER', label: 'Otros' }
  ];

  constructor(
    private readonly catalog: CatalogService,
    private readonly changeDetector: ChangeDetectorRef
  ) {
    this.loadEvents();
  }

  get filteredEvents(): TicketEvent[] {
    const query = this.searchText.trim().toLocaleLowerCase();
    return this.events.filter(event => {
      const matchesCategory = this.categoryFilter === 'ALL' || event.category === this.categoryFilter;
      const searchIn = `${event.title} ${event.description} ${event.venueName} ${event.city}`.toLocaleLowerCase();
      return matchesCategory && (!query || searchIn.includes(query));
    });
  }

  get selectedZone() {
    return this.selectedEvent?.zones.find(zone => zone.id === this.selectedZoneId) ?? null;
  }

  get minimumPrice(): number | null {
    const prices = (this.selectedEvent?.zones ?? []).map(zone => zone.price);
    return prices.length ? Math.min(...prices) : null;
  }

  get checkoutTotal(): number {
    return (this.selectedZone?.price ?? 0) * this.quantity;
  }

  loadEvents(): void {
    this.loading = true;
    this.loadError = '';
    this.catalog.publicEvents().subscribe({
      next: events => {
        this.events = events;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: (error: HttpErrorResponse) => {
        this.loading = false;
        this.loadError = error.status === 0
          ? 'No se pudo conectar con Ticketing. Inténtalo nuevamente en unos minutos.'
          : 'No se pudieron cargar los eventos.';
        this.changeDetector.markForCheck();
      }
    });
  }

  chooseCategory(category: CategoryFilter): void {
    this.categoryFilter = category;
  }

  openEvent(event: TicketEvent): void {
    this.selectedEvent = event;
    this.selectedZoneId = null;
    this.checkoutNotice = '';
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  backToEvents(): void {
    this.selectedEvent = null;
    this.selectedZoneId = null;
    this.checkoutNotice = '';
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  selectZone(zoneId: number): void {
    this.selectedZoneId = zoneId;
    this.quantity = 1;
    this.checkoutNotice = '';
    window.setTimeout(() => {
      document.getElementById('checkout')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    });
  }

  simulatePayment(): void {
    this.checkoutNotice =
      'Demostración únicamente: no se realizó ningún cobro, no se creó una entrada y no se envió correo ni WhatsApp.';
  }

  categoryLabel(category: EventCategory): string {
    return this.categories.find(item => item.value === category)?.label ?? 'Eventos';
  }

  fromPrice(event: TicketEvent): number | null {
    const prices = event.zones.map(zone => zone.price);
    return prices.length ? Math.min(...prices) : null;
  }
}
