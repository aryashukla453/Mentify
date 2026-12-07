package com.mentify.mapper;

import com.mentify.dto.AvailabilityView;
import com.mentify.dto.BookingView;
import com.mentify.dto.ConnectionView;
import com.mentify.entity.Availability;
import com.mentify.entity.Booking;
import com.mentify.entity.MentorshipConnection;
import com.mentify.entity.enums.BookingStatus;
import com.mentify.entity.enums.ConnectionStatus;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Entity -> view conversion for connections, availability and bookings (call inside a transaction). */
@Component
public class SchedulingMapper {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH);
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    /** @param viewerIsMentor true when the viewer is the mentor of this connection */
    public ConnectionView toConnectionView(MentorshipConnection c, boolean viewerIsMentor, Long mentorProfileId) {
        ConnectionStatus s = c.getStatus();
        boolean pending = s == ConnectionStatus.PENDING;
        return new ConnectionView(c.getId(),
                viewerIsMentor ? c.getMentee().getFullName() : c.getMentor().getFullName(),
                viewerIsMentor ? null : mentorProfileId,
                s.name(), c.getIntroMessage(),
                c.getCreatedAt() == null ? "" : c.getCreatedAt().format(STAMP),
                c.getRespondedAt() == null ? "" : c.getRespondedAt().format(STAMP),
                viewerIsMentor && pending, viewerIsMentor && pending,
                !viewerIsMentor && pending, !viewerIsMentor && s == ConnectionStatus.ACCEPTED);
    }

    public AvailabilityView toAvailabilityView(Availability a) {
        return new AvailabilityView(a.getId(), a.getDayOfWeek().name(),
                a.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                a.getStartTime().format(TIME), a.getEndTime().format(TIME), a.getSlotMinutes(), a.isActive());
    }

    public BookingView toBookingView(Booking b, Long viewerId, LocalDateTime now) {
        boolean viewerIsMentor = b.getMentor().getId().equals(viewerId);
        BookingStatus s = b.getStatus();
        boolean upcoming = now.isBefore(b.getStartAt());
        boolean active = s == BookingStatus.REQUESTED || s == BookingStatus.CONFIRMED;
        return new BookingView(b.getId(),
                viewerIsMentor ? b.getMentee().getFullName() : b.getMentor().getFullName(),
                b.getStartAt().format(DATE), b.getStartAt().format(TIME), b.getEndAt().format(TIME),
                (int) Duration.between(b.getStartAt(), b.getEndAt()).toMinutes(), s.name(), b.getTopic(),
                viewerIsMentor && s == BookingStatus.REQUESTED && upcoming,
                viewerIsMentor && s == BookingStatus.REQUESTED && upcoming,
                active && upcoming,
                viewerIsMentor && s == BookingStatus.CONFIRMED && !now.isBefore(b.getEndAt()));
    }
}
