package com.eventhub;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Shared helpers for HTTP-level tests. Every test creates its own users and events with unique
 * names/codes, so tests do not depend on each other or on execution order.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    protected static final String PASSWORD = "secret123";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    protected static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    protected JsonNode body(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }

    protected MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return token == null ? request : request.header("Authorization", "Bearer " + token);
    }

    protected MvcResult postJson(String url, String token, Object payload, int expectedStatus) throws Exception {
        return mvc.perform(withToken(post(url), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andExpect(status().is(expectedStatus))
                .andReturn();
    }

    protected MvcResult putJson(String url, String token, Object payload, int expectedStatus) throws Exception {
        return mvc.perform(withToken(put(url), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(payload)))
                .andExpect(status().is(expectedStatus))
                .andReturn();
    }

    protected MvcResult deleteJson(String url, String token, int expectedStatus) throws Exception {
        return mvc.perform(withToken(delete(url), token))
                .andExpect(status().is(expectedStatus))
                .andReturn();
    }

    protected MvcResult getJson(String url, String token, int expectedStatus) throws Exception {
        return mvc.perform(withToken(get(url), token))
                .andExpect(status().is(expectedStatus))
                .andReturn();
    }

    /** Registers a fresh user and returns its JWT. */
    protected String registerUserToken() throws Exception {
        MvcResult result = postJson("/api/auth/register", null,
                Map.of("name", "Test User", "email", unique("user") + "@test.dev", "password", PASSWORD), 201);
        return body(result).get("token").asText();
    }

    /** Logs in as the seeded admin account and returns its JWT. */
    protected String adminToken() throws Exception {
        MvcResult result = postJson("/api/auth/login", null,
                Map.of("email", adminEmail, "password", adminPassword), 200);
        return body(result).get("token").asText();
    }

    protected Map<String, Object> eventPayload(String code, Instant startsAt, String price, int seats) {
        return Map.of(
                "code", code,
                "name", "Event " + code,
                "venue", "Grand Hall",
                "category", "concert",
                "startsAt", startsAt.truncatedTo(ChronoUnit.SECONDS).toString(),
                "price", price,
                "seats", seats);
    }

    /** Creates an event as admin and returns the created resource. */
    protected JsonNode createEvent(String adminToken, Instant startsAt, String price, int seats) throws Exception {
        MvcResult result = postJson("/api/events", adminToken,
                eventPayload(unique("EVT").toUpperCase(), startsAt, price, seats), 201);
        return body(result);
    }

    protected Instant inDays(long days) {
        return Instant.now().plus(days, ChronoUnit.DAYS);
    }
}
