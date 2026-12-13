package com.eventhub.web;

import com.eventhub.security.AuthenticatedUser;
import com.eventhub.service.BookingService;
import com.eventhub.web.dto.BookRequest;
import com.eventhub.web.dto.BookingResponse;
import java.time.Clock;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Booking endpoints for the logged-in user. */
@RestController
public class BookingController {

    private final BookingService bookingService;
    private final Clock clock;

    public BookingController(BookingService bookingService, Clock clock) {
        this.bookingService = bookingService;
        this.clock = clock;
    }

    @PostMapping("/api/events/{id}/book")
    public ResponseEntity<BookingResponse> book(@PathVariable Long id,
                                                @RequestBody BookRequest request,
                                                @AuthenticationPrincipal AuthenticatedUser user) {
        var booking = bookingService.book(user.id(), id, request.tickets());
        return ResponseEntity.status(HttpStatus.CREATED).body(BookingResponse.from(booking, clock.instant()));
    }

    @GetMapping("/api/bookings/me")
    public List<BookingResponse> myBookings(@AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.listForUser(user.id()).stream()
                .map(booking -> BookingResponse.from(booking, clock.instant()))
                .toList();
    }

    @PostMapping("/api/bookings/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return BookingResponse.from(bookingService.cancel(user.id(), id), clock.instant());
    }
}
