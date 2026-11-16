package com.eventosestadio.ticketing.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

@Entity
@Table(name = "event_zones", uniqueConstraints = {
        @UniqueConstraint(name = "uk_event_venue_zone", columnNames = {"event_id", "venue_zone_id"})
})
public class EventZone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private TicketEvent event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venue_zone_id", nullable = false)
    private VenueZone venueZone;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int capacity;

    protected EventZone() {
    }

    public EventZone(TicketEvent event, VenueZone venueZone, BigDecimal price, int capacity) {
        this.event = event;
        this.venueZone = venueZone;
        this.price = price;
        this.capacity = capacity;
    }

    public void update(BigDecimal price, int capacity) {
        this.price = price;
        this.capacity = capacity;
    }

    public Long getId() {
        return id;
    }

    public TicketEvent getEvent() {
        return event;
    }

    public VenueZone getVenueZone() {
        return venueZone;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getCapacity() {
        return capacity;
    }
}
