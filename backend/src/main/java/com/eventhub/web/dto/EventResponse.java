package com.eventhub.web.dto;

import com.eventhub.domain.Event;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Event as seen by clients. {@code bookable} is computed on the server clock (seats left and not
 * started yet) so the UI can disable the Book button without trusting the browser's clock.
 */
public record EventResponse(
        Long id,
        String code,
        String name,
        String venue,
        String category,
        Instant startsAt,
        BigDecimal price,
        int seatsAvailable,
        boolean bookable) {

    public static EventResponse from(Event event, Instant now) {
        boolean bookable = event.getSeatsAvailable() > 0 && !event.hasStarted(now);
        return new EventResponse(event.getId(), event.getCode(), event.getName(), event.getVenue(),
                event.getCategory(), event.getStartsAt(), event.getPrice(), event.getSeatsAvailable(), bookable);
    }
}
