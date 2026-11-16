package com.eventosestadio.ticketing.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "events")
public class TicketEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private EventCategory category;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventStatus status;

    protected TicketEvent() {
    }

    public TicketEvent(
            String title, String description, LocalDateTime startsAt, Venue venue, EventCategory category) {
        this.title = title;
        this.description = description;
        this.startsAt = startsAt;
        this.venue = venue;
        this.category = category == null ? EventCategory.OTHER : category;
        this.status = EventStatus.DRAFT;
    }

    public void publish() {
        this.status = EventStatus.PUBLISHED;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public EventCategory getCategory() {
        return category == null ? EventCategory.OTHER : category;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public Venue getVenue() {
        return venue;
    }

    public EventStatus getStatus() {
        return status;
    }
}
