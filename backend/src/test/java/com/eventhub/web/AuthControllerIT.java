package com.eventhub.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventhub.IntegrationTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

class AuthControllerIT extends IntegrationTestBase {

    @Test
    void registerCreatesAUserAndReturnsAToken() throws Exception {
        String email = unique("new") + "@test.dev";

        MvcResult result = postJson("/api/auth/register", null,
                Map.of("name", "New Person", "email", email, "password", PASSWORD), 201);

        JsonNode response = body(result);
        assertThat(response.get("token").asText()).isNotBlank();
        assertThat(response.get("user").get("email").asText()).isEqualTo(email);
        assertThat(response.get("user").get("role").asText()).isEqualTo("USER");
        assertThat(response.get("user").has("passwordHash")).isFalse();
    }

    @Test
    void registerCannotSelfAssignTheAdminRole() throws Exception {
        MvcResult result = postJson("/api/auth/register", null,
                Map.of("name", "Sneaky", "email", unique("sneaky") + "@test.dev",
                        "password", PASSWORD, "role", "ADMIN"), 201);

        assertThat(body(result).get("user").get("role").asText()).isEqualTo("USER");
    }

    @Test
    void registerRejectsADuplicateEmail() throws Exception {
        String email = unique("dup") + "@test.dev";
        Map<String, String> payload = Map.of("name", "Dup", "email", email, "password", PASSWORD);
        postJson("/api/auth/register", null, payload, 201);

        MvcResult result = postJson("/api/auth/register", null, payload, 409);

        assertThat(body(result).get("message").asText()).containsIgnoringCase("already");
    }

    @Test
    void registerValidatesTheRequestBody() throws Exception {
        MvcResult result = postJson("/api/auth/register", null,
                Map.of("name", "", "email", "not-an-email", "password", "short"), 400);

        JsonNode fieldErrors = body(result).get("fieldErrors");
        assertThat(fieldErrors.has("name")).isTrue();
        assertThat(fieldErrors.has("email")).isTrue();
        assertThat(fieldErrors.has("password")).isTrue();
    }

    @Test
    void loginReturnsATokenThatUnlocksProtectedEndpoints() throws Exception {
        String email = unique("login") + "@test.dev";
        postJson("/api/auth/register", null,
                Map.of("name", "Login User", "email", email, "password", PASSWORD), 201);

        MvcResult login = postJson("/api/auth/login", null, Map.of("email", email, "password", PASSWORD), 200);
        String token = body(login).get("token").asText();

        getJson("/api/events", token, 200);
    }

    @Test
    void loginRejectsAWrongPassword() throws Exception {
        String email = unique("wrongpw") + "@test.dev";
        postJson("/api/auth/register", null,
                Map.of("name", "Someone", "email", email, "password", PASSWORD), 201);

        postJson("/api/auth/login", null, Map.of("email", email, "password", "not-the-password"), 401);
    }

    @Test
    void protectedEndpointsRequireAToken() throws Exception {
        getJson("/api/events", null, 401);
        getJson("/api/bookings/me", null, 401);
    }

    @Test
    void aGarbageTokenIsRejected() throws Exception {
        getJson("/api/events", "garbage.token.value", 401);
    }
}
