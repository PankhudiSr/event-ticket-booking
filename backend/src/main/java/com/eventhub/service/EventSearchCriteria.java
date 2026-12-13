package com.eventhub.service;

import java.math.BigDecimal;
import java.time.Instant;

/** Optional filters for event search; any field may be null/blank. */
public record EventSearchCriteria(
        String name,
        String venue,
        String category,
        Instant from,
        Instant to,
        BigDecimal minPrice,
        BigDecimal maxPrice) {
}
