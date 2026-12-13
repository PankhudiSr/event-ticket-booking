package com.eventhub.security;

import com.eventhub.domain.Role;

/** The principal placed in the SecurityContext for an authenticated request. */
public record AuthenticatedUser(Long id, String email, Role role) {
}
