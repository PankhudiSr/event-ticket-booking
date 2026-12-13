package com.eventhub.service;

import com.eventhub.domain.Event;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Builds the dynamic WHERE clause for event search from whichever filters were supplied. */
final class EventSpecifications {

    private EventSpecifications() {
    }

    /** Upcoming events (start after {@code now}) matching every supplied filter. */
    static Specification<Event> upcomingMatching(EventSearchCriteria criteria, Instant now) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThan(root.<Instant>get("startsAt"), now));

            if (hasText(criteria.name())) {
                predicates.add(cb.like(cb.lower(root.get("name")), contains(criteria.name())));
            }
            if (hasText(criteria.venue())) {
                predicates.add(cb.like(cb.lower(root.get("venue")), contains(criteria.venue())));
            }
            if (hasText(criteria.category())) {
                predicates.add(cb.equal(cb.lower(root.get("category")), criteria.category().trim().toLowerCase()));
            }
            if (criteria.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Instant>get("startsAt"), criteria.from()));
            }
            if (criteria.to() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.<Instant>get("startsAt"), criteria.to()));
            }
            if (criteria.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("price"), criteria.minPrice()));
            }
            if (criteria.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("price"), criteria.maxPrice()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String contains(String value) {
        return "%" + value.trim().toLowerCase() + "%";
    }
}
