package com.eventhub.web;

import com.eventhub.domain.Event;
import com.eventhub.service.EventSearchCriteria;
import com.eventhub.service.EventService;
import com.eventhub.web.dto.EventRequest;
import com.eventhub.web.dto.EventResponse;
import com.eventhub.web.dto.SeatsRequest;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Event catalogue endpoints. Reads need a login; writes need the ADMIN role. */
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;
    private final Clock clock;

    public EventController(EventService eventService, Clock clock) {
        this.eventService = eventService;
        this.clock = clock;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EventResponse> create(@Valid @RequestBody EventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(eventService.create(request)));
    }

    @GetMapping
    public List<EventResponse> listUpcoming() {
        return eventService.listUpcoming().stream().map(this::toResponse).toList();
    }

    /** Filters: name, venue (partial, case-insensitive), category (exact), from/to (ISO instants), price range. */
    @GetMapping("/search")
    public List<EventResponse> search(@RequestParam(required = false) String name,
                                      @RequestParam(required = false) String venue,
                                      @RequestParam(required = false) String category,
                                      @RequestParam(required = false) Instant from,
                                      @RequestParam(required = false) Instant to,
                                      @RequestParam(required = false) BigDecimal minPrice,
                                      @RequestParam(required = false) BigDecimal maxPrice) {
        EventSearchCriteria criteria = new EventSearchCriteria(name, venue, category, from, to, minPrice, maxPrice);
        return eventService.search(criteria).stream().map(this::toResponse).toList();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public EventResponse update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
        return toResponse(eventService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        eventService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/add-seats")
    @PreAuthorize("hasRole('ADMIN')")
    public EventResponse addSeats(@PathVariable Long id, @Valid @RequestBody SeatsRequest request) {
        return toResponse(eventService.addSeats(id, request.seats()));
    }

    private EventResponse toResponse(Event event) {
        return EventResponse.from(event, clock.instant());
    }
}
