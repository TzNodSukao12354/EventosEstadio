package com.eventosestadio.ticketing.catalog;

import com.eventosestadio.ticketing.catalog.CatalogDtos.EventRequest;
import com.eventosestadio.ticketing.catalog.CatalogDtos.EventView;
import com.eventosestadio.ticketing.catalog.CatalogDtos.EventZoneRequest;
import com.eventosestadio.ticketing.catalog.CatalogDtos.EventZoneUpdateRequest;
import com.eventosestadio.ticketing.catalog.CatalogDtos.VenueRequest;
import com.eventosestadio.ticketing.catalog.CatalogDtos.VenueView;
import com.eventosestadio.ticketing.catalog.CatalogDtos.VenueZoneRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/api/events")
    public List<EventView> publicEvents() {
        return catalogService.listPublicEvents();
    }

    @GetMapping("/api/admin/venues")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public List<VenueView> venues() {
        return catalogService.listVenues();
    }

    @PostMapping("/api/admin/venues")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public VenueView createVenue(@RequestBody VenueRequest request) {
        return catalogService.createVenue(request);
    }

    @PostMapping("/api/admin/venues/{venueId}/zones")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public VenueView addVenueZone(@PathVariable Long venueId, @RequestBody VenueZoneRequest request) {
        return catalogService.addVenueZone(venueId, request);
    }

    @GetMapping("/api/admin/events")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public List<EventView> adminEvents() {
        return catalogService.listAdminEvents();
    }

    @PostMapping("/api/admin/events")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public EventView createEvent(@RequestBody EventRequest request) {
        return catalogService.createEvent(request);
    }

    @PostMapping("/api/admin/events/{eventId}/zones")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public EventView addEventZone(@PathVariable Long eventId, @RequestBody EventZoneRequest request) {
        return catalogService.addEventZone(eventId, request);
    }

    @PutMapping("/api/admin/events/{eventId}/zones/{eventZoneId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public EventView updateEventZone(
            @PathVariable Long eventId,
            @PathVariable Long eventZoneId,
            @RequestBody EventZoneUpdateRequest request) {
        return catalogService.updateEventZone(eventId, eventZoneId, request);
    }

    @DeleteMapping("/api/admin/events/{eventId}/zones/{eventZoneId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public EventView deleteEventZone(
            @PathVariable Long eventId,
            @PathVariable Long eventZoneId) {
        return catalogService.deleteEventZone(eventId, eventZoneId);
    }

    @PatchMapping("/api/admin/events/{eventId}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public EventView publishEvent(@PathVariable Long eventId) {
        return catalogService.publishEvent(eventId);
    }
}
