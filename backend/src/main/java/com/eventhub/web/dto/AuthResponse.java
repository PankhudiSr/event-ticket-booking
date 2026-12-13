package com.eventhub.web.dto;

/** Returned by register and login: the JWT to send as a Bearer token plus the user's profile. */
public record AuthResponse(String token, UserResponse user) {
}
