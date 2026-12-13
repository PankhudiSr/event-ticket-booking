package com.eventhub.web.dto;

import com.eventhub.domain.Role;
import com.eventhub.domain.User;

/** Public view of a user - never exposes the password hash. */
public record UserResponse(Long id, String name, String email, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
