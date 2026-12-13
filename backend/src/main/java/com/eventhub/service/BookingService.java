package com.eventhub.service;

import com.eventhub.domain.Booking;
import com.eventhub.domain.Event;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.UserRepository;
import com.eventhub.web.error.BadRequestException;
import com.eventhub.web.error.ConflictException;
import com.eventhub.web.error.ForbiddenException;
import com.eventhub.web.error.NotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Booking and cancellation rules. Both operations lock the event row first, so concurrent
 * requests for the same event are serialised and seats can never be oversold or double-restored.
 */
@Service
public class BookingService {

    private final EventRepository events;
    private final BookingRepository bookings;
    private final UserRepository users;
    private final Clock clock;

    public BookingService(EventRepository events, BookingRepository bookings,
                          UserRepository users, Clock clock) {
        this.events = events;
        this.bookings = bookings;
        this.users = users;
        this.clock = clock;
    }

    @Transactional
    public Booking book(Long userId, Long eventId, Integer tickets) {
        Event event = events.findByIdForUpdate(eventId).orElseThrow(() -> eventNotFound(eventId));
        Instant now = clock.instant();

        if (event.hasStarted(now)) {
            throw new ConflictException("This event has already started and can no longer be booked");
        }
        validateTicketCount(tickets, event.getSeatsAvailable());

        event.reserve(tickets);
        BigDecimal total = event.getPrice().multiply(BigDecimal.valueOf(tickets));
        return bookings.save(new Booking(users.getReferenceById(userId), event, tickets, total, now));
    }

    @Transactional
    public Booking cancel(Long userId, Long bookingId) {
        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking " + bookingId + " not found"));
        if (!booking.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You can only cancel your own bookings");
        }

        Long eventId = booking.getEvent().getId();
        Event event = events.findByIdForUpdate(eventId).orElseThrow(() -> eventNotFound(eventId));
        // The booking references the event through a lazy proxy; make sure it is fully loaded
        // before the transaction ends, because the controller reads event fields afterwards.
        Hibernate.initialize(booking.getEvent());

        if (booking.isCancelled()) {
            throw new ConflictException("This booking is already cancelled");
        }
        if (event.hasStarted(clock.instant())) {
            throw new ConflictException("The event has already started, so this booking can no longer be cancelled");
        }

        event.release(booking.getTickets());
        booking.markCancelled();
        return booking;
    }

    @Transactional(readOnly = true)
    public List<Booking> listForUser(Long userId) {
        return bookings.findByUserIdOrderByBookedAtDesc(userId);
    }

    private static void validateTicketCount(Integer tickets, int seatsAvailable) {
        if (tickets == null || tickets < 1) {
            throw new BadRequestException("Number of tickets must be a whole number of at least 1");
        }
        if (tickets > seatsAvailable) {
            throw new BadRequestException("Only " + seatsAvailable + " seat(s) available, but "
                    + tickets + " ticket(s) were requested");
        }
    }

    private static NotFoundException eventNotFound(Long eventId) {
        return new NotFoundException("Event " + eventId + " not found");
    }
}
