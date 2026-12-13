package com.eventhub.service;

import com.eventhub.domain.Role;
import com.eventhub.domain.User;
import com.eventhub.repository.UserRepository;
import com.eventhub.security.JwtService;
import com.eventhub.web.dto.AuthResponse;
import com.eventhub.web.dto.LoginRequest;
import com.eventhub.web.dto.RegisterRequest;
import com.eventhub.web.dto.UserResponse;
import com.eventhub.web.error.ConflictException;
import com.eventhub.web.error.UnauthorizedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registration and login. Emails are compared case-insensitively (stored lower-cased). */
@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalise(request.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = users.save(new User(request.name().trim(), email,
                passwordEncoder.encode(request.password()), Role.USER));
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Same message for unknown email and wrong password so accounts cannot be enumerated.
        User user = users.findByEmail(normalise(request.email()))
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));
        return toResponse(user);
    }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), UserResponse.from(user));
    }

    private static String normalise(String email) {
        return email.trim().toLowerCase();
    }
}
