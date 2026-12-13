package com.eventhub.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Body of POST /api/events/{id}/add-seats. */
public record SeatsRequest(@NotNull @Min(value = 1, message = "must be at least 1") Integer seats) {
}
