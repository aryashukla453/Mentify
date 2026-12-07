package com.mentify.controller.api;

import com.mentify.dto.BookingRequestForm;
import com.mentify.dto.BookingView;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Bookings", description = "Session booking: mentee requests/cancels, mentor confirms/rejects/cancels/completes")
public class BookingApiController {

    private final BookingService bookingService;

    public BookingApiController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Operation(summary = "Mentee: request a session (startAt ISO date-time, durationMinutes, topic)")
    @PostMapping("/api/mentee/mentors/{profileId}/bookings")
    public ResponseEntity<BookingView> request(@AuthenticationPrincipal AuthenticatedUser user,
                                               @PathVariable Long profileId,
                                               @Valid @RequestBody BookingRequestForm form) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.request(user.getId(), profileId, form));
    }

    @Operation(summary = "Mentee: my sessions")
    @GetMapping("/api/mentee/bookings")
    public List<BookingView> menteeBookings(@AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.forMentee(user.getId());
    }

    @Operation(summary = "Mentee: cancel a session that has not started")
    @PostMapping("/api/mentee/bookings/{id}/cancel")
    public BookingView menteeCancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return bookingService.cancel(user.getId(), id);
    }

    @Operation(summary = "Mentor: my sessions")
    @GetMapping("/api/mentor/bookings")
    public List<BookingView> mentorBookings(@AuthenticationPrincipal AuthenticatedUser user) {
        return bookingService.forMentor(user.getId());
    }

    @Operation(summary = "Mentor: confirm a requested session")
    @PostMapping("/api/mentor/bookings/{id}/confirm")
    public BookingView confirm(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return bookingService.confirm(user.getId(), id);
    }

    @Operation(summary = "Mentor: reject a requested session")
    @PostMapping("/api/mentor/bookings/{id}/reject")
    public BookingView reject(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return bookingService.reject(user.getId(), id);
    }

    @Operation(summary = "Mentor: cancel a session that has not started")
    @PostMapping("/api/mentor/bookings/{id}/cancel")
    public BookingView mentorCancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return bookingService.cancel(user.getId(), id);
    }

    @Operation(summary = "Mentor: mark a confirmed session as completed (after it ended)")
    @PostMapping("/api/mentor/bookings/{id}/complete")
    public BookingView complete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return bookingService.complete(user.getId(), id);
    }
}
