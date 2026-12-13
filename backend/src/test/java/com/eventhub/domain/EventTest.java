package com.eventhub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Pure domain tests: seat arithmetic and the "has started" rule live on the Event itself. */
class EventTest {

    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");

    private Event eventStartingAt(Instant startsAt, int seats) {
        return new Event("EVT-1", "Rock Night", "Main Arena", "concert", startsAt, new BigDecimal("50.00"), seats);
    }

    @Test
    void reservingTicketsDecreasesSeatsAvailable() {
        Event event = eventStartingAt(NOW.plusSeconds(3600), 10);

        event.reserve(4);

        assertThat(event.getSeatsAvailable()).isEqualTo(6);
    }

    @Test
    void reservingMoreThanAvailableIsRejectedAndSeatsStayUnchanged() {
        Event event = eventStartingAt(NOW.plusSeconds(3600), 3);

        assertThatThrownBy(() -> event.reserve(4)).isInstanceOf(IllegalArgumentException.class);

        assertThat(event.getSeatsAvailable()).isEqualTo(3);
    }

    @Test
    void reservingZeroOrNegativeTicketsIsRejected() {
        Event event = eventStartingAt(NOW.plusSeconds(3600), 3);

        assertThatThrownBy(() -> event.reserve(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> event.reserve(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(event.getSeatsAvailable()).isEqualTo(3);
    }

    @Test
    void releasingTicketsIncreasesSeatsAvailable() {
        Event event = eventStartingAt(NOW.plusSeconds(3600), 3);

        event.release(2);

        assertThat(event.getSeatsAvailable()).isEqualTo(5);
    }

    @Test
    void addingSeatsIncreasesSeatsAvailable() {
        Event event = eventStartingAt(NOW.plusSeconds(3600), 3);

        event.addSeats(50);

        assertThat(event.getSeatsAvailable()).isEqualTo(53);
    }

    @Test
    void addingZeroOrNegativeSeatsIsRejected() {
        Event event = eventStartingAt(NOW.plusSeconds(3600), 3);

        assertThatThrownBy(() -> event.addSeats(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> event.addSeats(-5)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void eventHasStartedOnceItsStartTimeIsReached() {
        assertThat(eventStartingAt(NOW.minusSeconds(1), 1).hasStarted(NOW)).isTrue();
        assertThat(eventStartingAt(NOW, 1).hasStarted(NOW)).isTrue();
        assertThat(eventStartingAt(NOW.plusSeconds(1), 1).hasStarted(NOW)).isFalse();
    }

    @Test
    void negativeInitialSeatsAreRejected() {
        assertThatThrownBy(() -> eventStartingAt(NOW.plusSeconds(60), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
