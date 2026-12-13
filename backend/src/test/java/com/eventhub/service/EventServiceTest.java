package com.eventhub.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eventhub.domain.Event;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.web.dto.EventRequest;
import com.eventhub.web.error.BadRequestException;
import com.eventhub.web.error.ConflictException;
import com.eventhub.web.error.NotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");

    @Mock
    private EventRepository events;

    @Mock
    private BookingRepository bookings;

    private EventService service;

    @BeforeEach
    void setUp() {
        service = new EventService(events, bookings, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private EventRequest request(String code, String category, Integer seats) {
        return new EventRequest(code, "Rock Night", "Main Arena", category,
                NOW.plusSeconds(3600), new BigDecimal("49.99"), seats);
    }

    private Event existingEvent(long id, String code, int seats) {
        Event event = new Event(code, "Old name", "Old venue", "concert",
                NOW.plusSeconds(7200), new BigDecimal("10.00"), seats);
        ReflectionTestUtils.setField(event, "id", id);
        return event;
    }

    @Test
    void createNormalisesCodeAndCategoryAndStoresTheEvent() {
        when(events.existsByCode("EVT-1")).thenReturn(false);
        when(events.save(any(Event.class))).thenAnswer(call -> call.getArgument(0));

        Event created = service.create(request("  evt-1 ", " Concert ", 100));

        assertThat(created.getCode()).isEqualTo("EVT-1");
        assertThat(created.getCategory()).isEqualTo("concert");
        assertThat(created.getSeatsAvailable()).isEqualTo(100);
        assertThat(created.getPrice()).isEqualByComparingTo("49.99");
    }

    @Test
    void createRejectsADuplicateEventCode() {
        when(events.existsByCode("EVT-1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("evt-1", "concert", 10)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("EVT-1");

        verify(events, never()).save(any());
    }

    @Test
    void createRequiresTheNumberOfSeats() {
        assertThatThrownBy(() -> service.create(request("EVT-1", "concert", null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("seats");
    }

    @Test
    void updateChangesDetailsButNotSeats() {
        Event existing = existingEvent(1L, "OLD-1", 5);
        when(events.findById(1L)).thenReturn(Optional.of(existing));
        when(events.existsByCodeAndIdNot("NEW-1", 1L)).thenReturn(false);

        Event updated = service.update(1L, request("new-1", "Theatre", 999));

        assertThat(updated.getCode()).isEqualTo("NEW-1");
        assertThat(updated.getCategory()).isEqualTo("theatre");
        assertThat(updated.getName()).isEqualTo("Rock Night");
        assertThat(updated.getSeatsAvailable()).isEqualTo(5);
    }

    @Test
    void updateRejectsACodeUsedByAnotherEvent() {
        Event existing = existingEvent(1L, "OLD-1", 5);
        when(events.findById(1L)).thenReturn(Optional.of(existing));
        when(events.existsByCodeAndIdNot("TAKEN", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, request("taken", "concert", null)))
                .isInstanceOf(ConflictException.class);

        assertThat(existing.getCode()).isEqualTo("OLD-1");
    }

    @Test
    void updateOfAMissingEventIsNotFound() {
        when(events.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, request("X", "concert", null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void addSeatsIncreasesCapacity() {
        Event existing = existingEvent(1L, "EVT-1", 5);
        when(events.findByIdForUpdate(1L)).thenReturn(Optional.of(existing));

        Event updated = service.addSeats(1L, 50);

        assertThat(updated.getSeatsAvailable()).isEqualTo(55);
    }

    @Test
    void addSeatsRejectsNonPositiveCounts() {
        assertThatThrownBy(() -> service.addSeats(1L, 0)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.addSeats(1L, -4)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.addSeats(1L, null)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void addSeatsToAMissingEventIsNotFound() {
        when(events.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addSeats(99L, 10)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteRemovesAnEventWithoutBookings() {
        Event existing = existingEvent(1L, "EVT-1", 5);
        when(events.findById(1L)).thenReturn(Optional.of(existing));
        when(bookings.existsByEventId(1L)).thenReturn(false);

        service.delete(1L);

        verify(events).delete(existing);
    }

    @Test
    void deleteIsRefusedWhenTheEventHasBookings() {
        Event existing = existingEvent(1L, "EVT-1", 5);
        when(events.findById(1L)).thenReturn(Optional.of(existing));
        when(bookings.existsByEventId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(ConflictException.class);

        verify(events, never()).delete(any(Event.class));
    }

    @Test
    void deleteOfAMissingEventIsNotFound() {
        when(events.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void listUpcomingAsksForEventsAfterNow() {
        List<Event> upcoming = List.of(existingEvent(1L, "EVT-1", 5));
        when(events.findByStartsAtAfterOrderByStartsAtAsc(NOW)).thenReturn(upcoming);

        assertThat(service.listUpcoming()).isSameAs(upcoming);
    }
}
