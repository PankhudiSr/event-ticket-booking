package com.eventhub.web.dto;

/**
 * Body of POST /api/events/{id}/book. Range checks (at least 1, at most the seats available) are
 * business rules enforced in the service, where the current seat count is known.
 */
public record BookRequest(Integer tickets) {
}
