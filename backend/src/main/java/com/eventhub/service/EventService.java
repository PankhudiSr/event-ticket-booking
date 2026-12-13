package com.eventhub.service;

import com.eventhub.domain.Event;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.web.dto.EventRequest;
import com.eventhub.web.error.BadRequestException;
import com.eventhub.web.error.ConflictException;
import com.eventhub.web.error.NotFoundException;
import java.time.Clock;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Event catalogue management and search. */
@Service
public class EventService {

    private final EventRepository events;
    private final BookingRepository bookings;
    private final Clock clock;

    public EventService(EventRepository events, BookingRepository bookings, Clock clock) {
        this.events = events;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Transactional
    public Event create(EventRequest request) {
        if (request.seats() == null) {
            throw new BadRequestException("seats is required when creating an event");
        }
        String code = normaliseCode(request.code());
        if (events.existsByCode(code)) {
            throw duplicateCode(code);
        }
        return events.save(new Event(code, request.name().trim(), request.venue().trim(),
                normaliseCategory(request.category()), request.startsAt(), request.price(), request.seats()));
    }

    @Transactional
    public Event update(Long id, EventRequest request) {
        Event event = findOrThrow(id);
        String code = normaliseCode(request.code());
        if (events.existsByCodeAndIdNot(code, id)) {
            throw duplicateCode(code);
        }
        event.updateDetails(code, request.name().trim(), request.venue().trim(),
                normaliseCategory(request.category()), request.startsAt(), request.price());
        return event;
    }

    @Transactional(readOnly = true)
    public List<Event> listUpcoming() {
        return events.findByStartsAtAfterOrderByStartsAtAsc(clock.instant());
    }

    @Transactional(readOnly = true)
    public List<Event> search(EventSearchCriteria criteria) {
        return events.findAll(EventSpecifications.upcomingMatching(criteria, clock.instant()),
                Sort.by("startsAt").ascending());
    }

    @Transactional
    public Event addSeats(Long id, Integer seats) {
        if (seats == null || seats < 1) {
            throw new BadRequestException("Seats to add must be a whole number of at least 1");
        }
        Event event = events.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        event.addSeats(seats);
        return event;
    }

    @Transactional
    public void delete(Long id) {
        Event event = findOrThrow(id);
        if (bookings.existsByEventId(id)) {
            throw new ConflictException("This event already has bookings and cannot be deleted");
        }
        events.delete(event);
    }

    private Event findOrThrow(Long id) {
        return events.findById(id).orElseThrow(() -> notFound(id));
    }

    private static NotFoundException notFound(Long id) {
        return new NotFoundException("Event " + id + " not found");
    }

    private static ConflictException duplicateCode(String code) {
        return new ConflictException("An event with code '" + code + "' already exists");
    }

    /** Codes are compared case-insensitively, so they are stored trimmed and upper-cased. */
    private static String normaliseCode(String code) {
        return code.trim().toUpperCase();
    }

    private static String normaliseCategory(String category) {
        return category.trim().toLowerCase();
    }
}
