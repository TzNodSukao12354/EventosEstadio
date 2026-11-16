package com.eventosestadio.ticketing.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventZoneRepository extends JpaRepository<EventZone, Long> {
    List<EventZone> findAllByEventIdOrderByVenueZoneNameAsc(Long eventId);

    Optional<EventZone> findByEventIdAndVenueZoneId(Long eventId, Long venueZoneId);

    Optional<EventZone> findByEvent_IdAndId(Long eventId, Long id);
}
