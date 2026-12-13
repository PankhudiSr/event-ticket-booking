package com.eventhub.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Body for creating and updating events. {@code seats} is the initial capacity and is required
 * on create only; on update it is ignored (use the add-seats endpoint to change capacity, so
 * the update cannot silently disagree with existing bookings).
 */
public record EventRequest(
        @NotBlank @Size(max = 50) String code,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 200) String venue,
        @NotBlank @Size(max = 50) String category,
        @NotNull Instant startsAt,
        @NotNull @DecimalMin(value = "0.00", message = "must not be negative") BigDecimal price,
        @Min(value = 0, message = "must not be negative") Integer seats) {
}
