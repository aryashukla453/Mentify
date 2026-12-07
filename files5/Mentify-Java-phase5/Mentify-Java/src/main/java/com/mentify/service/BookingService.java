package com.mentify.service;

import com.mentify.dto.BookingRequestForm;
import com.mentify.dto.BookingView;
import java.util.List;

/**
 * Session bookings. Lifecycle: REQUESTED -> CONFIRMED | REJECTED (mentor); REQUESTED/CONFIRMED -> CANCELLED (either party,
 * before the start); CONFIRMED -> COMPLETED (mentor, after the end). Only REQUESTED and CONFIRMED occupy a slot.
 */
public interface BookingService {

    /**
     * Mentee requests a session with a mentor who accepted the mentee's connection request. Validates date, time, duration,
     * the mentor's availability and overlaps (mentor and mentee) inside one transaction that locks the mentor row;
     * the database guard (BookingSlotGuard) is the last line of defence.
     */
    BookingView request(Long menteeUserId, Long mentorProfileId, BookingRequestForm form);

    BookingView confirm(Long mentorUserId, Long bookingId);

    BookingView reject(Long mentorUserId, Long bookingId);

    /** Either participant cancels a REQUESTED or CONFIRMED session that has not started yet. */
    BookingView cancel(Long userId, Long bookingId);

    BookingView complete(Long mentorUserId, Long bookingId);

    List<BookingView> forMentee(Long menteeUserId);

    List<BookingView> forMentor(Long mentorUserId);
}
