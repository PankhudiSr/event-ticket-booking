package com.eventhub.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventhub.IntegrationTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

class EventControllerIT extends IntegrationTestBase {

    private String admin;
    private String user;

    @BeforeEach
    void logIn() throws Exception {
        admin = adminToken();
        user = registerUserToken();
    }

    private Set<Long> ids(JsonNode array) {
        Set<Long> ids = new HashSet<>();
        array.forEach(node -> ids.add(node.get("id").asLong()));
        return ids;
    }

    private Map<String, Object> payload(String venue, String category, Instant startsAt, String price) {
        Map<String, Object> payload = new HashMap<>(
                eventPayload(unique("EVT").toUpperCase(), startsAt, price, 20));
        payload.put("venue", venue);
        payload.put("category", category);
        return payload;
    }

    private long create(Map<String, Object> payload) throws Exception {
        return body(postJson("/api/events", admin, payload, 201)).get("id").asLong();
    }

    // ---------- create ----------

    @Test
    void adminCanCreateAnEvent() throws Exception {
        Instant startsAt = inDays(5);
        Map<String, Object> payload = eventPayload("  eventhub-" + unique("c"), startsAt, "49.99", 120);

        JsonNode created = body(postJson("/api/events", admin, payload, 201));

        assertThat(created.get("id").asLong()).isPositive();
        assertThat(created.get("code").asText()).startsWith("EVENTHUB-");
        assertThat(created.get("category").asText()).isEqualTo("concert");
        assertThat(created.get("price").decimalValue()).isEqualByComparingTo(new BigDecimal("49.99"));
        assertThat(created.get("seatsAvailable").asInt()).isEqualTo(120);
        assertThat(created.get("bookable").asBoolean()).isTrue();
    }

    @Test
    void normalUsersCannotCreateEvents() throws Exception {
        postJson("/api/events", user, eventPayload(unique("EVT"), inDays(3), "10.00", 10), 403);
    }

    @Test
    void creatingAnEventWithADuplicateCodeIsRejected() throws Exception {
        String code = unique("DUP").toUpperCase();
        postJson("/api/events", admin, eventPayload(code, inDays(3), "10.00", 10), 201);

        MvcResult result = postJson("/api/events", admin,
                eventPayload(code.toLowerCase(), inDays(4), "20.00", 5), 409);

        assertThat(body(result).get("message").asText()).contains(code);
    }

    @Test
    void creatingAnEventValidatesTheBody() throws Exception {
        Map<String, Object> bad = new HashMap<>(eventPayload(unique("EVT"), inDays(3), "10.00", 10));
        bad.put("name", "");
        bad.put("price", "-5");
        bad.put("seats", -1);

        JsonNode fieldErrors = body(postJson("/api/events", admin, bad, 400)).get("fieldErrors");

        assertThat(fieldErrors.has("name")).isTrue();
        assertThat(fieldErrors.has("price")).isTrue();
        assertThat(fieldErrors.has("seats")).isTrue();
    }

    // ---------- list ----------

    @Test
    void listShowsUpcomingEventsAndHidesPastOnes() throws Exception {
        long upcoming = create(payload("Venue", "concert", inDays(2), "10.00"));
        long past = create(payload("Venue", "concert", inDays(-2), "10.00"));

        Set<Long> listed = ids(body(getJson("/api/events", user, 200)));

        assertThat(listed).contains(upcoming).doesNotContain(past);
    }

    // ---------- search ----------

    @Test
    void searchByNameIsCaseInsensitiveAndPartial() throws Exception {
        Map<String, Object> payload = payload("Venue", "concert", inDays(2), "10.00");
        String token = unique("Zebra");
        payload.put("name", "Night of the " + token);
        long id = create(payload);
        create(payload("Venue", "concert", inDays(2), "10.00"));

        JsonNode found = body(getJson("/api/events/search?name=" + token.toLowerCase(), user, 200));

        assertThat(ids(found)).containsExactly(id);
    }

    @Test
    void searchByVenueAndCategory() throws Exception {
        String venue = unique("Venue");
        long theatre = create(payload(venue, "theatre", inDays(2), "10.00"));
        create(payload(venue, "sports", inDays(2), "10.00"));

        assertThat(ids(body(getJson("/api/events/search?venue=" + venue, user, 200)))).hasSize(2);
        assertThat(ids(body(getJson("/api/events/search?venue=" + venue + "&category=THEATRE", user, 200))))
                .containsExactly(theatre);
        assertThat(ids(body(getJson("/api/events/search?venue=" + venue + "&category=conference", user, 200))))
                .isEmpty();
    }

    @Test
    void searchByPriceRange() throws Exception {
        String venue = unique("Venue");
        long cheap = create(payload(venue, "concert", inDays(2), "10.00"));
        long pricey = create(payload(venue, "concert", inDays(2), "90.00"));
        String base = "/api/events/search?venue=" + venue;

        assertThat(ids(body(getJson(base + "&minPrice=50", user, 200)))).containsExactly(pricey);
        assertThat(ids(body(getJson(base + "&maxPrice=50", user, 200)))).containsExactly(cheap);
        assertThat(ids(body(getJson(base + "&minPrice=5&maxPrice=100", user, 200))))
                .containsExactlyInAnyOrder(cheap, pricey);
    }

    @Test
    void searchByDateRange() throws Exception {
        String venue = unique("Venue");
        long soon = create(payload(venue, "concert", inDays(10), "10.00"));
        long later = create(payload(venue, "concert", inDays(20), "10.00"));
        String base = "/api/events/search?venue=" + venue;

        assertThat(ids(body(getJson(base + "&from=" + inDays(15), user, 200)))).containsExactly(later);
        assertThat(ids(body(getJson(base + "&to=" + inDays(15), user, 200)))).containsExactly(soon);
        assertThat(ids(body(getJson(base + "&from=" + inDays(5) + "&to=" + inDays(25), user, 200))))
                .containsExactlyInAnyOrder(soon, later);
    }

    @Test
    void searchNeverReturnsPastEvents() throws Exception {
        String venue = unique("Venue");
        create(payload(venue, "concert", inDays(-3), "10.00"));

        assertThat(ids(body(getJson("/api/events/search?venue=" + venue, user, 200)))).isEmpty();
    }

    // ---------- update ----------

    @Test
    void adminCanUpdateAnEventAndSeatsAreUntouched() throws Exception {
        JsonNode created = createEvent(admin, inDays(5), "10.00", 30);
        String code = created.get("code").asText();
        Map<String, Object> changes = new HashMap<>(eventPayload(code, inDays(6), "15.00", 999));
        changes.put("name", "Renamed Show");

        JsonNode updated = body(putJson("/api/events/" + created.get("id").asLong(), admin, changes, 200));

        assertThat(updated.get("name").asText()).isEqualTo("Renamed Show");
        assertThat(updated.get("price").decimalValue()).isEqualByComparingTo("15.00");
        assertThat(updated.get("seatsAvailable").asInt()).isEqualTo(30);
    }

    @Test
    void updatingToACodeOwnedByAnotherEventIsRejected() throws Exception {
        JsonNode first = createEvent(admin, inDays(5), "10.00", 30);
        JsonNode second = createEvent(admin, inDays(5), "10.00", 30);
        Map<String, Object> changes = eventPayload(first.get("code").asText(), inDays(6), "15.00", 30);

        putJson("/api/events/" + second.get("id").asLong(), admin, changes, 409);
    }

    @Test
    void normalUsersCannotUpdateEvents() throws Exception {
        JsonNode created = createEvent(admin, inDays(5), "10.00", 30);

        putJson("/api/events/" + created.get("id").asLong(), user,
                eventPayload(created.get("code").asText(), inDays(6), "15.00", 30), 403);
    }

    @Test
    void updatingAnUnknownEventIsNotFound() throws Exception {
        putJson("/api/events/987654321", admin, eventPayload(unique("EVT"), inDays(6), "15.00", 30), 404);
    }

    // ---------- delete ----------

    @Test
    void adminCanDeleteAnEvent() throws Exception {
        long id = createEvent(admin, inDays(5), "10.00", 30).get("id").asLong();

        deleteJson("/api/events/" + id, admin, 204);

        assertThat(ids(body(getJson("/api/events", user, 200)))).doesNotContain(id);
        deleteJson("/api/events/" + id, admin, 404);
    }

    @Test
    void normalUsersCannotDeleteEvents() throws Exception {
        long id = createEvent(admin, inDays(5), "10.00", 30).get("id").asLong();

        deleteJson("/api/events/" + id, user, 403);
    }

    // ---------- add seats ----------

    @Test
    void adminCanAddSeats() throws Exception {
        long id = createEvent(admin, inDays(5), "10.00", 30).get("id").asLong();

        JsonNode updated = body(postJson("/api/events/" + id + "/add-seats", admin, Map.of("seats", 50), 200));

        assertThat(updated.get("seatsAvailable").asInt()).isEqualTo(80);
    }

    @Test
    void addingZeroOrNegativeSeatsIsRejected() throws Exception {
        long id = createEvent(admin, inDays(5), "10.00", 30).get("id").asLong();

        postJson("/api/events/" + id + "/add-seats", admin, Map.of("seats", 0), 400);
        postJson("/api/events/" + id + "/add-seats", admin, Map.of("seats", -3), 400);

        JsonNode listed = body(getJson("/api/events", user, 200));
        for (JsonNode event : listed) {
            if (event.get("id").asLong() == id) {
                assertThat(event.get("seatsAvailable").asInt()).isEqualTo(30);
            }
        }
    }

    @Test
    void normalUsersCannotAddSeats() throws Exception {
        long id = createEvent(admin, inDays(5), "10.00", 30).get("id").asLong();

        postJson("/api/events/" + id + "/add-seats", user, Map.of("seats", 5), 403);
    }

    @Test
    void addingSeatsToAnUnknownEventIsNotFound() throws Exception {
        postJson("/api/events/987654321/add-seats", admin, Map.of("seats", 5), 404);
    }
}
