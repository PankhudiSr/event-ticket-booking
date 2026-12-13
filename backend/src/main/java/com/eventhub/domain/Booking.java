package com.eventhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** A user's purchase of one or more tickets for an event. */
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    /**
     * Lazy on purpose: cancelling loads the booking first and then locks the event row. An eagerly
     * loaded event would already sit in the persistence context with possibly stale seat counts.
     */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(nullable = false)
    private int tickets;

    /** Ticket price at the time of booking multiplied by the number of tickets. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;

    @Column(nullable = false)
    private Instant bookedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    /** Required by JPA. */
    protected Booking() {
    }

    public Booking(User user, Event event, int tickets, BigDecimal totalPrice, Instant bookedAt) {
        this.user = user;
        this.event = event;
        this.tickets = tickets;
        this.totalPrice = totalPrice;
        this.bookedAt = bookedAt;
        this.status = BookingStatus.CONFIRMED;
    }

    public void markCancelled() {
        this.status = BookingStatus.CANCELLED;
    }

    public boolean isCancelled() {
        return status == BookingStatus.CANCELLED;
    }

    /** A booking can be cancelled while it is confirmed and its event has not started. */
    public boolean isCancellable(Instant now) {
        return status == BookingStatus.CONFIRMED && !event.hasStarted(now);
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Event getEvent() {
        return event;
    }

    public int getTickets() {
        return tickets;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public Instant getBookedAt() {
        return bookedAt;
    }

    public BookingStatus getStatus() {
        return status;
    }
}
