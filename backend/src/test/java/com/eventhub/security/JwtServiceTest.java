package com.eventhub.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventhub.domain.Role;
import com.eventhub.domain.User;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-unit-test-secret";
    private static final Instant T0 = Instant.parse("2026-12-13T10:00:00Z");

    private JwtService serviceAt(Instant now) {
        return new JwtService(SECRET, 60, Clock.fixed(now, ZoneOffset.UTC));
    }

    private User user(long id) {
        User user = new User("Ann", "ann@test.dev", "hash", Role.USER);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void tokenRoundTripsTheUserId() {
        JwtService service = serviceAt(T0);

        String token = service.generateToken(user(42L));

        assertThat(service.parseUserId(token)).contains(42L);
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService service = serviceAt(T0);
        String token = service.generateToken(user(42L));

        assertThat(service.parseUserId(token + "x")).isEmpty();
    }

    @Test
    void garbageIsRejected() {
        assertThat(serviceAt(T0).parseUserId("not-a-jwt")).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String token = new JwtService("another-secret-another-secret-another-secret!!", 60,
                Clock.fixed(T0, ZoneOffset.UTC)).generateToken(user(1L));

        assertThat(serviceAt(T0).parseUserId(token)).isEmpty();
    }

    @Test
    void expiredTokenIsRejected() {
        String token = serviceAt(T0).generateToken(user(42L));

        JwtService twoHoursLater = serviceAt(T0.plusSeconds(2 * 3600));

        assertThat(twoHoursLater.parseUserId(token)).isEmpty();
    }
}
