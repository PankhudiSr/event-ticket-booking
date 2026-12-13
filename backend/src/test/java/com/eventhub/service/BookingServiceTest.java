package com.eventhub.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eventhub.domain.Booking;
import com.eventhub.domain.BookingStatus;
import com.eventhub.domain.Event;
import com.eventhub.domain.Role;
import com.eventhub.domain.User;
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
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/** Booking rules tested against a frozen clock so "started" / "past" cases are deterministic. */
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");
    private static final long USER_ID = 7L;
    private static final long EVENT_ID = 1L;
    private static final long BOOKING_ID = 5L;

    @Mock
    private EventRepository events;

    @Mock
    private BookingRepository bookings;

    @Mock
    private UserRepository users;

    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingService(events, bookings, users, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Event eventAt(Instant startsAt, int seats) {
        Event event = new Event("EVT-1", "Rock Night", "Main Arena", "concert",
                startsAt, new BigDecimal("25.00"), seats);
        ReflectionTestUtils.setField(event, "id", EVENT_ID);
        return event;
    }

    private User user(long id) {
        User user = new User("Ann", "ann" + id + "@test.dev", "hash", Role.USER);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private Booking bookingOf(User owner, Event event, int tickets) {
        Booking booking = new Booking(owner, event, tickets,
                event.getPrice().multiply(BigDecimal.valueOf(tickets)), NOW.minusSeconds(60));
        ReflectionTestUtils.setField(booking, "id", BOOKING_ID);
        return booking;
    }

    // ---------- book ----------

    @Test
    void bookingStoresARecordAndReducesSeats() {
        Event event = eventAt(NOW.plusSeconds(3600), 10);
        User ann = user(USER_ID);
        when(events.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));
        when(users.getReferenceById(USER_ID)).thenReturn(ann);
        when(bookings.save(any(Booking.class))).thenAnswer(call -> call.getArgument(0));

        Booking booking = service.book(USER_ID, EVENT_ID, 3);

        assertThat(booking.getUser()).isSameAs(ann);
        assertThat(booking.getEvent()).isSameAs(event);
        assertThat(booking.getTickets()).isEqualTo(3);
        assertThat(booking.getTotalPrice()).isEqualByComparingTo("75.00");
        assertThat(booking.getBookedAt()).isEqualTo(NOW);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(event.getSeatsAvailable()).isEqualTo(7);
    }

    @Test
    void bookingTheLastSeatsIsAllowed() {
        Event event = eventAt(NOW.plusSeconds(3600), 2);
        when(events.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));
        when(users.getReferenceById(USER_ID)).thenReturn(user(USER_ID));
        when(bookings.save(any(Booking.class))).thenAnswer(call -> call.getArgument(0));

        service.book(USER_ID, EVENT_ID, 2);

        assertThat(event.getSeatsAvailable()).isZero();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1, -50})
    void ticketCountMustBeAWholeNumberOfAtLeastOne(Integer tickets) {
        Event event = eventAt(NOW.plusSeconds(3600), 10);
        when(events.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.book(USER_ID, EVENT_ID, tickets))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("at least 1");

        assertThat(event.getSeatsAvailable()).isEqualTo(10);
        verify(bookings, never()).save(any());
    }

    @Test
    void ticketCountCannotExceedTheSeatsAvailable() {
        Event event = eventAt(NOW.plusSeconds(3600), 10);
        when(events.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.book(USER_ID, EVENT_ID, 11))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("10");

        assertThat(event.getSeatsAvailable()).isEqualTo(10);
        verify(bookings, never()).save(any());
    }

    @Test
    void aSoldOutEventCannotBeBooked() {
        Event event = eventAt(NOW.plusSeconds(3600), 0);
        when(events.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.book(USER_ID, EVENT_ID, 1))
                .isInstanceOf(BadRequestException.class);

        verify(bookings, never()).save(any());
    }

    @Test
    void anEventThatHasAlreadyStartedCannotBeBooked() {
        Event event = eventAt(NOW.minusSeconds(1), 10);
        when(events.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.book(USER_ID, EVENT_ID, 1))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("started");

        assertThat(event.getSeatsAvailable()).isEqualTo(10);
        verify(bookings, never()).save(any());
    }

    @Test
    void anEventStartingRightNowCannotBeBooked() {
        Event event = eventAt(NOW, 10);
        when(events.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.book(USER_ID, EVENT_ID, 1)).isInstanceOf(ConflictException.class);
    }

    @Test
    void bookingAnUnknownEventIsNotFound() {
        when(events.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.book(USER_ID, 99L, 1)).isInstanceOf(NotFoundException.class);
    }

    // ---------- cancel ----------

    @Test
    void theOwnerCanCancelAndTicketsReturnToTheEvent() {
        Event event = eventAt(NOW.plusSeconds(3600), 8);
        Booking booking = bookingOf(user(USER_ID), event, 2);
        when(bookings.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
        when(events.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));

        Booking cancelled = service.cancel(USER_ID, BOOKING_ID);

        assertThat(cancelled.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(event.getSeatsAvailable()).isEqualTo(10);
    }

    @Test
    void someoneElseCannotCancelABooking() {
        Event event = eventAt(NOW.plusSeconds(3600), 8);
        Booking booking = bookingOf(user(USER_ID), event, 2);
        when(bookings.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.cancel(USER_ID + 1, BOOKING_ID))
                .isInstanceOf(ForbiddenException.class);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(event.getSeatsAvailable()).isEqualTo(8);
    }

    @Test
    void aBookingCannotBeCancelledTwice() {
        Event event = eventAt(NOW.plusSeconds(3600), 10);
        Booking booking = bookingOf(user(USER_ID), event, 2);
        booking.markCancelled();
        when(bookings.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
        when(events.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.cancel(USER_ID, BOOKING_ID))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already cancelled");

        assertThat(event.getSeatsAvailable()).isEqualTo(10);
    }

    @Test
    void aBookingCannotBeCancelledAfterTheEventStarted() {
        Event event = eventAt(NOW.minusSeconds(1), 8);
        Booking booking = bookingOf(user(USER_ID), event, 2);
        when(bookings.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
        when(events.findByIdForUpdate(EVENT_ID)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.cancel(USER_ID, BOOKING_ID))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("started");

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(event.getSeatsAvailable()).isEqualTo(8);
    }

    @Test
    void cancellingAnUnknownBookingIsNotFound() {
        when(bookings.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancel(USER_ID, 99L)).isInstanceOf(NotFoundException.class);
    }

    // ---------- list ----------

    @Test
    void listForUserReturnsTheRepositoryResult() {
        List<Booking> mine = List.of(bookingOf(user(USER_ID), eventAt(NOW.plusSeconds(60), 5), 1));
        when(bookings.findByUserIdOrderByBookedAtDesc(USER_ID)).thenReturn(mine);

        assertThat(service.listForUser(USER_ID)).isSameAs(mine);
    }
}
