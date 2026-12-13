package com.eventhub.web.dto;

import com.eventhub.domain.Booking;
import com.eventhub.domain.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;

/** A booking together with the event details the UI needs to render it. */
public record BookingResponse(
        Long id,
        Long eventId,
        String eventCode,
        String eventName,
        String venue,
        Instant startsAt,
        int tickets,
        BigDecimal totalPrice,
        Instant bookedAt,
        BookingStatus status,
        boolean cancellable) {

    public static BookingResponse from(Booking booking, Instant now) {
        var event = booking.getEvent();
        return new BookingResponse(booking.getId(), event.getId(), event.getCode(), event.getName(),
                event.getVenue(), event.getStartsAt(), booking.getTickets(), booking.getTotalPrice(),
                booking.getBookedAt(), booking.getStatus(), booking.isCancellable(now));
    }
}
