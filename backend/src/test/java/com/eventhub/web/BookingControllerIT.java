package com.eventhub.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventhub.IntegrationTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookingControllerIT extends IntegrationTestBase {

    private String admin;
    private String user;

    @BeforeEach
    void logIn() throws Exception {
        admin = adminToken();
        user = registerUserToken();
    }

    private JsonNode book(String token, long eventId, Object tickets, int expectedStatus) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("tickets", tickets);
        return body(postJson("/api/events/" + eventId + "/book", token, payload, expectedStatus));
    }

    private int seatsOf(long eventId) throws Exception {
        for (JsonNode event : body(getJson("/api/events", user, 200))) {
            if (event.get("id").asLong() == eventId) {
                return event.get("seatsAvailable").asInt();
            }
        }
        throw new AssertionError("Event " + eventId + " not in upcoming list");
    }

    private long upcomingEvent(String price, int seats) throws Exception {
        return createEvent(admin, inDays(5), price, seats).get("id").asLong();
    }

    // ---------- booking ----------

    @Test
    void bookingCreatesAConfirmedRecordAndReducesSeats() throws Exception {
        long eventId = upcomingEvent("25.00", 10);

        JsonNode booking = book(user, eventId, 3, 201);

        assertThat(booking.get("eventId").asLong()).isEqualTo(eventId);
        assertThat(booking.get("tickets").asInt()).isEqualTo(3);
        assertThat(booking.get("totalPrice").decimalValue()).isEqualByComparingTo("75.00");
        assertThat(booking.get("status").asText()).isEqualTo("CONFIRMED");
        assertThat(booking.get("bookedAt").asText()).isNotBlank();
        assertThat(booking.get("cancellable").asBoolean()).isTrue();
        assertThat(seatsOf(eventId)).isEqualTo(7);
    }

    @Test
    void bookingRequiresAuthentication() throws Exception {
        long eventId = upcomingEvent("25.00", 10);

        postJson("/api/events/" + eventId + "/book", null, Map.of("tickets", 1), 401);
    }

    @Test
    void invalidTicketCountsAreRejectedAndSeatsDoNotChange() throws Exception {
        long eventId = upcomingEvent("25.00", 10);

        book(user, eventId, 0, 400);
        book(user, eventId, -2, 400);
        book(user, eventId, 1.5, 400);
        book(user, eventId, "two", 400);
        book(user, eventId, null, 400);

        assertThat(seatsOf(eventId)).isEqualTo(10);
    }

    @Test
    void cannotBookMoreTicketsThanSeatsAvailable() throws Exception {
        long eventId = upcomingEvent("25.00", 4);

        JsonNode error = book(user, eventId, 5, 400);

        assertThat(error.get("message").asText()).contains("4");
        assertThat(seatsOf(eventId)).isEqualTo(4);
    }

    @Test
    void aSoldOutEventRejectsFurtherBookings() throws Exception {
        long eventId = upcomingEvent("25.00", 2);
        book(user, eventId, 2, 201);

        book(registerUserToken(), eventId, 1, 400);

        assertThat(seatsOf(eventId)).isZero();
    }

    @Test
    void aPastEventCannotBeBooked() throws Exception {
        long pastEventId = createEvent(admin, inDays(-1), "25.00", 10).get("id").asLong();

        JsonNode error = book(user, pastEventId, 1, 409);

        assertThat(error.get("message").asText()).containsIgnoringCase("started");
    }

    @Test
    void bookingAnUnknownEventIsNotFound() throws Exception {
        book(user, 987654321L, 1, 404);
    }

    @Test
    void theBookingKeepsThePriceFromTheTimeOfBooking() throws Exception {
        JsonNode event = createEvent(admin, inDays(5), "25.00", 10);
        long eventId = event.get("id").asLong();
        book(user, eventId, 2, 201);

        putJson("/api/events/" + eventId, admin,
                eventPayload(event.get("code").asText(), inDays(5), "99.00", 10), 200);

        JsonNode mine = body(getJson("/api/bookings/me", user, 200));
        assertThat(mine.get(0).get("totalPrice").decimalValue()).isEqualByComparingTo("50.00");
    }

    // ---------- my bookings ----------

    @Test
    void myBookingsListsOnlyMyOwnBookingsNewestFirst() throws Exception {
        long first = upcomingEvent("10.00", 10);
        long second = upcomingEvent("20.00", 10);
        String someoneElse = registerUserToken();
        book(user, first, 1, 201);
        book(user, second, 2, 201);
        book(someoneElse, first, 4, 201);

        JsonNode mine = body(getJson("/api/bookings/me", user, 200));
        JsonNode theirs = body(getJson("/api/bookings/me", someoneElse, 200));

        assertThat(mine).hasSize(2);
        assertThat(mine.get(0).get("eventId").asLong()).isEqualTo(second);
        assertThat(mine.get(1).get("eventId").asLong()).isEqualTo(first);
        assertThat(theirs).hasSize(1);
        assertThat(theirs.get(0).get("tickets").asInt()).isEqualTo(4);
    }

    // ---------- cancelling ----------

    @Test
    void cancellingReturnsTicketsToTheEvent() throws Exception {
        long eventId = upcomingEvent("25.00", 10);
        long bookingId = book(user, eventId, 3, 201).get("id").asLong();

        JsonNode cancelled = body(postJson("/api/bookings/" + bookingId + "/cancel", user, Map.of(), 200));

        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(cancelled.get("cancellable").asBoolean()).isFalse();
        assertThat(seatsOf(eventId)).isEqualTo(10);
    }

    @Test
    void aBookingCannotBeCancelledTwice() throws Exception {
        long eventId = upcomingEvent("25.00", 10);
        long bookingId = book(user, eventId, 3, 201).get("id").asLong();
        postJson("/api/bookings/" + bookingId + "/cancel", user, Map.of(), 200);

        postJson("/api/bookings/" + bookingId + "/cancel", user, Map.of(), 409);

        assertThat(seatsOf(eventId)).isEqualTo(10);
    }

    @Test
    void onlyTheOwnerCanCancelABooking() throws Exception {
        long eventId = upcomingEvent("25.00", 10);
        long bookingId = book(user, eventId, 3, 201).get("id").asLong();

        postJson("/api/bookings/" + bookingId + "/cancel", registerUserToken(), Map.of(), 403);
        postJson("/api/bookings/" + bookingId + "/cancel", admin, Map.of(), 403);

        assertThat(seatsOf(eventId)).isEqualTo(7);
        assertThat(body(getJson("/api/bookings/me", user, 200)).get(0).get("status").asText())
                .isEqualTo("CONFIRMED");
    }

    @Test
    void cancellingAnUnknownBookingIsNotFound() throws Exception {
        postJson("/api/bookings/987654321/cancel", user, Map.of(), 404);
    }

    @Test
    void anEventWithBookingsCannotBeDeleted() throws Exception {
        long eventId = upcomingEvent("25.00", 10);
        book(user, eventId, 1, 201);

        deleteJson("/api/events/" + eventId, admin, 409);
    }
}
