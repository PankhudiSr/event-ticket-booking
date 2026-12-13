package com.eventhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.DynamicUpdate;

/**
 * A bookable event. The seat arithmetic and the "has started" rule live here so that every
 * caller enforces the same invariants (seats never go negative, tickets are positive).
 */
@Entity
@Table(name = "events")
// Only write columns that actually changed, so editing an event's details can never overwrite
// seatsAvailable with a stale value read before a concurrent booking committed.
@DynamicUpdate
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Business identifier, unique across all events (stored trimmed and upper-cased). */
    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String venue;

    /** Free-form category such as concert, conference, sports or theatre (stored lower-cased). */
    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private Instant startsAt;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int seatsAvailable;

    /** Required by JPA. */
    protected Event() {
    }

    public Event(String code, String name, String venue, String category,
                 Instant startsAt, BigDecimal price, int seatsAvailable) {
        if (seatsAvailable < 0) {
            throw new IllegalArgumentException("Seats available cannot be negative");
        }
        updateDetails(code, name, venue, category, startsAt, price);
        this.seatsAvailable = seatsAvailable;
    }

    /** Replaces all descriptive details. Seats are changed only through {@link #addSeats}/{@link #reserve}. */
    public void updateDetails(String code, String name, String venue, String category,
                              Instant startsAt, BigDecimal price) {
        this.code = code;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.startsAt = startsAt;
        this.price = price;
    }

    /** Takes {@code tickets} seats out of the pool. */
    public void reserve(int tickets) {
        if (tickets < 1) {
            throw new IllegalArgumentException("Tickets must be at least 1");
        }
        if (tickets > seatsAvailable) {
            throw new IllegalArgumentException(
                    "Only " + seatsAvailable + " seat(s) available, requested " + tickets);
        }
        seatsAvailable -= tickets;
    }

    /** Returns {@code tickets} seats to the pool (used when a booking is cancelled). */
    public void release(int tickets) {
        if (tickets < 1) {
            throw new IllegalArgumentException("Tickets must be at least 1");
        }
        seatsAvailable += tickets;
    }

    /** Adds brand-new capacity to the event. */
    public void addSeats(int seats) {
        if (seats < 1) {
            throw new IllegalArgumentException("Seats to add must be at least 1");
        }
        seatsAvailable += seats;
    }

    /** True once {@code now} has reached the start time. */
    public boolean hasStarted(Instant now) {
        return !now.isBefore(startsAt);
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getVenue() {
        return venue;
    }

    public String getCategory() {
        return category;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getSeatsAvailable() {
        return seatsAvailable;
    }
}
