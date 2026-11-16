import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export interface VenueZone {
  id: number;
  name: string;
  color: string;
  capacity: number;
}

export interface Venue {
  id: number;
  name: string;
  address: string;
  city: string;
  type: string | null;
  capacity: number;
  zones: VenueZone[];
}

export interface EventZone {
  id: number;
  venueZoneId: number;
  name: string;
  color: string;
  price: number;
  capacity: number;
  draftPrice?: number;
  draftCapacity?: number;
}

export type EventCategory = 'CONCERT' | 'FESTIVAL' | 'SPORT' | 'THEATRE' | 'PARTY' | 'OTHER';

export interface TicketEvent {
  id: number;
  title: string;
  description: string;
  startsAt: string;
  status: 'DRAFT' | 'PUBLISHED' | 'CANCELLED';
  category: EventCategory;
  venueId: number;
  venueName: string;
  city: string;
  zones: EventZone[];
}

@Injectable({ providedIn: 'root' })
export class CatalogService {
  private readonly apiUrl = this.resolveApiUrl();

  constructor(private readonly http: HttpClient) {}

  publicEvents(): Observable<TicketEvent[]> {
    return this.http.get<TicketEvent[]>(`${this.apiUrl}/api/events`);
  }

  venues(): Observable<Venue[]> {
    return this.http.get<Venue[]>(`${this.apiUrl}/api/admin/venues`);
  }

  createVenue(request: {
    name: string;
    address: string;
    city: string;
    type: string;
    capacity: number;
  }): Observable<Venue> {
    return this.http.post<Venue>(`${this.apiUrl}/api/admin/venues`, request);
  }

  addVenueZone(
    venueId: number,
    request: { name: string; color: string; capacity: number }
  ): Observable<Venue> {
    return this.http.post<Venue>(`${this.apiUrl}/api/admin/venues/${venueId}/zones`, request);
  }

  adminEvents(): Observable<TicketEvent[]> {
    return this.http.get<TicketEvent[]>(`${this.apiUrl}/api/admin/events`);
  }

  createEvent(request: {
    title: string;
    description: string;
    startsAt: string;
    category: EventCategory;
    venueId: number;
  }): Observable<TicketEvent> {
    return this.http.post<TicketEvent>(`${this.apiUrl}/api/admin/events`, request);
  }

  addEventZone(
    eventId: number,
    request: { venueZoneId: number; price: number; capacity: number | null }
  ): Observable<TicketEvent> {
    return this.http.post<TicketEvent>(`${this.apiUrl}/api/admin/events/${eventId}/zones`, request);
  }

  updateEventZone(
    eventId: number,
    zoneId: number,
    request: { price: number; capacity: number }
  ): Observable<TicketEvent> {
    return this.http.put<TicketEvent>(
      `${this.apiUrl}/api/admin/events/${eventId}/zones/${zoneId}`,
      request
    );
  }

  deleteEventZone(eventId: number, zoneId: number): Observable<TicketEvent> {
    return this.http.delete<TicketEvent>(`${this.apiUrl}/api/admin/events/${eventId}/zones/${zoneId}`);
  }

  publishEvent(eventId: number): Observable<TicketEvent> {
    return this.http.patch<TicketEvent>(`${this.apiUrl}/api/admin/events/${eventId}/publish`, {});
  }

  private resolveApiUrl(): string {
    const configured = typeof window !== 'undefined'
      ? window.__TICKETING_CONFIG__?.apiUrl?.trim()
      : '';
    return (configured || 'http://localhost:8081').replace(/\/+$/, '');
  }
}
