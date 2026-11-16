package com.eventosestadio.ticketing.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VenueZoneRepository extends JpaRepository<VenueZone, Long> {
    List<VenueZone> findAllByVenueIdOrderByNameAsc(Long venueId);

    Optional<VenueZone> findByIdAndVenueId(Long id, Long venueId);
}
