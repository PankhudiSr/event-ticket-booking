package com.eventhub.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eventhub.domain.Role;
import com.eventhub.domain.User;
import com.eventhub.repository.UserRepository;
import com.eventhub.security.JwtService;
import com.eventhub.web.dto.AuthResponse;
import com.eventhub.web.dto.LoginRequest;
import com.eventhub.web.dto.RegisterRequest;
import com.eventhub.web.error.ConflictException;
import com.eventhub.web.error.UnauthorizedException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;

    @Mock
    private JwtService jwtService;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, encoder, jwtService);
    }

    @Test
    void registerStoresHashedPasswordAndNormalisedEmailWithUserRole() {
        when(users.existsByEmail("ann@test.dev")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");

        AuthResponse response = service.register(new RegisterRequest("Ann", "  Ann@Test.dev ", "secret123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("ann@test.dev");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("secret123");
        assertThat(encoder.matches("secret123", saved.getValue().getPasswordHash())).isTrue();
        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.user().email()).isEqualTo("ann@test.dev");
    }

    @Test
    void registerRejectsAnEmailThatIsAlreadyTaken() {
        when(users.existsByEmail("ann@test.dev")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest("Ann", "ann@test.dev", "secret123")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already");

        verify(users, never()).save(any());
    }

    @Test
    void loginReturnsATokenForValidCredentials() {
        User user = new User("Ann", "ann@test.dev", encoder.encode("secret123"), Role.USER);
        when(users.findByEmail("ann@test.dev")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-token");

        AuthResponse response = service.login(new LoginRequest("ANN@test.dev", "secret123"));

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.user().role()).isEqualTo(Role.USER);
    }

    @Test
    void loginRejectsAWrongPassword() {
        User user = new User("Ann", "ann@test.dev", encoder.encode("secret123"), Role.USER);
        when(users.findByEmail("ann@test.dev")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login(new LoginRequest("ann@test.dev", "wrong-password")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void loginRejectsAnUnknownEmailWithTheSameError() {
        when(users.findByEmail("nobody@test.dev")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@test.dev", "secret123")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }
}
