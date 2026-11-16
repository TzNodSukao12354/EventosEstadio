package com.eventosestadio.ticketing.catalog;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record VenueRequest(String name, String address, String city, String type, Integer capacity) {
    }

    public record VenueZoneRequest(String name, String color, Integer capacity) {
    }

    public record EventRequest(
            String title,
            String description,
            LocalDateTime startsAt,
            EventCategory category,
            Long venueId) {
    }

    public record EventZoneRequest(Long venueZoneId, BigDecimal price, Integer capacity) {
    }

    public record EventZoneUpdateRequest(BigDecimal price, Integer capacity) {
    }

    public record VenueZoneView(Long id, String name, String color, int capacity) {
    }

    public record VenueView(
            Long id,
            String name,
            String address,
            String city,
            String type,
            int capacity,
            List<VenueZoneView> zones) {
    }

    public record EventZoneView(
            Long id,
            Long venueZoneId,
            String name,
            String color,
            BigDecimal price,
            int capacity) {
    }

    public record EventView(
            Long id,
            String title,
            String description,
            LocalDateTime startsAt,
            EventStatus status,
            EventCategory category,
            Long venueId,
            String venueName,
            String city,
            List<EventZoneView> zones) {
    }
}
