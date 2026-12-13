package com.eventhub.repository;

import com.eventhub.domain.Booking;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Fetches each booking's event in the same query because the event association is lazy. */
    @EntityGraph(attributePaths = "event")
    List<Booking> findByUserIdOrderByBookedAtDesc(Long userId);

    boolean existsByEventId(Long eventId);
}
