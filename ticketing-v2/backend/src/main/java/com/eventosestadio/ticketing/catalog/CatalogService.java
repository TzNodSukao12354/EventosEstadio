package com.eventosestadio.ticketing.catalog;

import com.eventosestadio.ticketing.catalog.CatalogDtos.EventRequest;
import com.eventosestadio.ticketing.catalog.CatalogDtos.EventView;
import com.eventosestadio.ticketing.catalog.CatalogDtos.EventZoneRequest;
import com.eventosestadio.ticketing.catalog.CatalogDtos.EventZoneUpdateRequest;
import com.eventosestadio.ticketing.catalog.CatalogDtos.EventZoneView;
import com.eventosestadio.ticketing.catalog.CatalogDtos.VenueRequest;
import com.eventosestadio.ticketing.catalog.CatalogDtos.VenueView;
import com.eventosestadio.ticketing.catalog.CatalogDtos.VenueZoneRequest;
import com.eventosestadio.ticketing.catalog.CatalogDtos.VenueZoneView;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class CatalogService {

    private static final String DEFAULT_ZONE_COLOR = "#176B58";
    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    private final VenueRepository venueRepository;
    private final VenueZoneRepository venueZoneRepository;
    private final TicketEventRepository eventRepository;
    private final EventZoneRepository eventZoneRepository;

    public CatalogService(
            VenueRepository venueRepository,
            VenueZoneRepository venueZoneRepository,
            TicketEventRepository eventRepository,
            EventZoneRepository eventZoneRepository) {
        this.venueRepository = venueRepository;
        this.venueZoneRepository = venueZoneRepository;
        this.eventRepository = eventRepository;
        this.eventZoneRepository = eventZoneRepository;
    }

    @Transactional(readOnly = true)
    public List<VenueView> listVenues() {
        return venueRepository.findAll().stream().map(this::toVenueView).toList();
    }

    @Transactional
    public VenueView createVenue(VenueRequest request) {
        requireText(request.name(), "El nombre del recinto");
        requireText(request.address(), "La dirección");
        requireText(request.city(), "La ciudad");
        requireText(request.type(), "El tipo de recinto");
        requirePositive(request.capacity(), "El aforo del recinto");

        Venue venue = venueRepository.save(new Venue(
                request.name().trim(),
                request.address().trim(),
                request.city().trim(),
                request.type().trim(),
                request.capacity()));
        return toVenueView(venue);
    }

    @Transactional
    public VenueView addVenueZone(Long venueId, VenueZoneRequest request) {
        Venue venue = findVenue(venueId);
        requireText(request.name(), "El nombre de la zona");
        requirePositive(request.capacity(), "El aforo de la zona");

        String color = request.color() == null || request.color().isBlank()
                ? DEFAULT_ZONE_COLOR
                : request.color().trim();
        if (!HEX_COLOR.matcher(color).matches()) {
            throw badRequest("El color de la zona debe ser un código hexadecimal de seis dígitos, como #176B58.");
        }

        List<VenueZone> existingZones = venueZoneRepository.findAllByVenueIdOrderByNameAsc(venueId);
        if (existingZones.stream().anyMatch(zone -> zone.getName().equalsIgnoreCase(request.name().trim()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una zona con ese nombre en este recinto.");
        }
        int usedCapacity = existingZones.stream().mapToInt(VenueZone::getCapacity).sum();
        if (usedCapacity + request.capacity() > venue.getCapacity()) {
            throw badRequest("La suma de las capacidades de las zonas no puede superar el aforo del recinto.");
        }

        venueZoneRepository.save(new VenueZone(
                venue, request.name().trim(), color.toUpperCase(Locale.ROOT), request.capacity()));
        return toVenueView(venue);
    }

    @Transactional(readOnly = true)
    public List<EventView> listPublicEvents() {
        return eventRepository.findAllByStatusOrderByStartsAtAsc(EventStatus.PUBLISHED)
                .stream().map(this::toEventView).toList();
    }

    @Transactional(readOnly = true)
    public List<EventView> listAdminEvents() {
        return eventRepository.findAllByOrderByStartsAtAsc().stream().map(this::toEventView).toList();
    }

    @Transactional
    public EventView createEvent(EventRequest request) {
        requireText(request.title(), "El nombre del evento");
        requireText(request.description(), "La descripción del evento");
        if (request.startsAt() == null || !request.startsAt().isAfter(LocalDateTime.now())) {
            throw badRequest("La fecha y hora del evento deben ser futuras.");
        }
        Venue venue = findVenue(request.venueId());
        TicketEvent event = eventRepository.save(new TicketEvent(
                request.title().trim(),
                request.description().trim(),
                request.startsAt(),
                venue,
                request.category()));
        return toEventView(event);
    }

    @Transactional
    public EventView addEventZone(Long eventId, EventZoneRequest request) {
        TicketEvent event = findEvent(eventId);
        requireDraft(event);
        if (request.venueZoneId() == null) {
            throw badRequest("Selecciona una zona física del recinto.");
        }
        VenueZone venueZone = venueZoneRepository.findByIdAndVenueId(
                        request.venueZoneId(), event.getVenue().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "La zona seleccionada no pertenece al recinto de este evento."));
        if (eventZoneRepository.findByEventIdAndVenueZoneId(eventId, venueZone.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esa zona ya está asignada a este evento.");
        }
        if (request.price() == null || request.price().signum() < 0 || request.price().scale() > 2) {
            throw badRequest("El precio debe ser igual o mayor que cero y tener como máximo dos decimales.");
        }
        int capacity = request.capacity() == null ? venueZone.getCapacity() : request.capacity();
        requirePositive(capacity, "El aforo de la zona para el evento");
        if (capacity > venueZone.getCapacity()) {
            throw badRequest("El aforo de la zona no puede superar su capacidad física.");
        }

        eventZoneRepository.save(new EventZone(event, venueZone, request.price(), capacity));
        return toEventView(event);
    }

    @Transactional
    public EventView updateEventZone(Long eventId, Long eventZoneId, EventZoneUpdateRequest request) {
        TicketEvent event = findEvent(eventId);
        requireDraft(event);
        EventZone eventZone = eventZoneRepository.findByEvent_IdAndId(eventId, eventZoneId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la zona del evento."));
        validateEventZone(request.price(), request.capacity(), eventZone.getVenueZone());
        eventZone.update(request.price(), request.capacity());
        return toEventView(event);
    }

    @Transactional
    public EventView deleteEventZone(Long eventId, Long eventZoneId) {
        TicketEvent event = findEvent(eventId);
        requireDraft(event);
        EventZone eventZone = eventZoneRepository.findByEvent_IdAndId(eventId, eventZoneId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la zona del evento."));
        eventZoneRepository.delete(eventZone);
        return toEventView(event);
    }

    @Transactional
    public EventView publishEvent(Long eventId) {
        TicketEvent event = findEvent(eventId);
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se pueden publicar eventos en borrador.");
        }
        if (!event.getStartsAt().isAfter(LocalDateTime.now())) {
            throw badRequest("No se puede publicar un evento cuya fecha ya pasó.");
        }
        if (eventZoneRepository.findAllByEventIdOrderByVenueZoneNameAsc(eventId).isEmpty()) {
            throw badRequest("Configura al menos una zona con precio antes de publicar el evento.");
        }
        event.publish();
        return toEventView(event);
    }

    private Venue findVenue(Long venueId) {
        if (venueId == null) {
            throw badRequest("Selecciona un recinto.");
        }
        return venueRepository.findById(venueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el recinto."));
    }

    private TicketEvent findEvent(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el evento."));
    }

    private static void validateEventZone(BigDecimal price, Integer capacity, VenueZone venueZone) {
        if (price == null || price.signum() < 0 || price.scale() > 2) {
            throw badRequest("El precio debe ser igual o mayor que cero y tener como máximo dos decimales.");
        }
        requirePositive(capacity, "El aforo de la zona para el evento");
        if (capacity > venueZone.getCapacity()) {
            throw badRequest("El aforo de la zona no puede superar su capacidad física.");
        }
    }

    private static void requireDraft(TicketEvent event) {
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se pueden modificar eventos en borrador.");
        }
    }

    private VenueView toVenueView(Venue venue) {
        List<VenueZoneView> zones = venueZoneRepository.findAllByVenueIdOrderByNameAsc(venue.getId())
                .stream()
                .map(zone -> new VenueZoneView(zone.getId(), zone.getName(), zone.getColor(), zone.getCapacity()))
                .toList();
        return new VenueView(
                venue.getId(), venue.getName(), venue.getAddress(), venue.getCity(),
                venue.getType(), venue.getCapacity(), zones);
    }

    private EventView toEventView(TicketEvent event) {
        List<EventZoneView> zones = eventZoneRepository.findAllByEventIdOrderByVenueZoneNameAsc(event.getId())
                .stream()
                .map(zone -> new EventZoneView(
                        zone.getId(),
                        zone.getVenueZone().getId(),
                        zone.getVenueZone().getName(),
                        zone.getVenueZone().getColor(),
                        zone.getPrice(),
                        zone.getCapacity()))
                .toList();
        return new EventView(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getStartsAt(),
                event.getStatus(),
                event.getCategory(),
                event.getVenue().getId(),
                event.getVenue().getName(),
                event.getVenue().getCity(),
                zones);
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw badRequest(field + " es obligatorio.");
        }
    }

    private static void requirePositive(Integer value, String field) {
        if (value == null || value <= 0) {
            throw badRequest(field + " debe ser mayor que cero.");
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
