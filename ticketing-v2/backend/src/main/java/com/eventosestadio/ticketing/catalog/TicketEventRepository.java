package com.eventosestadio.ticketing.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketEventRepository extends JpaRepository<TicketEvent, Long> {
    List<TicketEvent> findAllByOrderByStartsAtAsc();

    List<TicketEvent> findAllByStatusOrderByStartsAtAsc(EventStatus status);
}
