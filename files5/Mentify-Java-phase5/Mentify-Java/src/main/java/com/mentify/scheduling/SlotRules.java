package com.mentify.scheduling;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * All date/time rules for availability and bookings as pure functions (no database, no Spring), so they are
 * easy to unit-test. Every check returns an error message, or Optional.empty() when the input is valid.
 */
public final class SlotRules {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private SlotRules() {
    }

    /** Validates a new weekly window against the permitted slot lengths and the mentor's other windows on that day. */
    public static Optional<String> checkNewWindow(LocalTime start, LocalTime end, int slotMinutes,
                                                  List<Integer> allowedDurations,
                                                  Collection<WeeklyWindow> sameDayWindows) {
        if (start == null || end == null) {
            return Optional.of("Start and end time are required");
        }
        if (!end.isAfter(start)) {
            return Optional.of("End time must be after start time");
        }
        if (!allowedDurations.contains(slotMinutes)) {
            return Optional.of("Slot length must be one of " + allowedDurations + " minutes");
        }
        long length = Duration.between(start, end).toMinutes();
        if (length < slotMinutes) {
            return Optional.of("The window must be at least one slot (" + slotMinutes + " minutes) long");
        }
        for (WeeklyWindow w : sameDayWindows) {
            if (start.isBefore(w.end()) && end.isAfter(w.start())) {
                return Optional.of("This window overlaps your existing window " + w.start().format(HH_MM)
                        + "-" + w.end().format(HH_MM));
            }
        }
        return Optional.empty();
    }

    /**
     * Validates a requested session start and length against the policy, the current time and the mentor's
     * active windows on that weekday. Does NOT check other bookings (that needs the database).
     */
    public static Optional<String> checkBooking(LocalDateTime start, int durationMinutes, LocalDateTime now,
                                                BookingPolicy policy, Collection<WeeklyWindow> windowsThatDay) {
        if (start == null) {
            return Optional.of("Choose a start date and time");
        }
        if (!policy.allowedDurations().contains(durationMinutes)) {
            return Optional.of("Duration must be one of " + policy.allowedDurations() + " minutes");
        }
        if (start.getSecond() != 0 || start.getNano() != 0) {
            return Optional.of("Start time must be a whole minute");
        }
        if (start.isBefore(now)) {
            return Optional.of("The session start is in the past");
        }
        if (start.isBefore(now.plusMinutes(policy.minLeadMinutes()))) {
            return Optional.of("Sessions must be booked at least " + policy.minLeadMinutes() + " minutes in advance");
        }
        if (start.isAfter(now.plusDays(policy.maxAdvanceDays()))) {
            return Optional.of("Sessions can be booked at most " + policy.maxAdvanceDays() + " days ahead");
        }
        LocalDateTime end = start.plusMinutes(durationMinutes);
        if (!end.toLocalDate().equals(start.toLocalDate())) {
            return Optional.of("A session must finish on the same day it starts");
        }
        LocalTime startTime = start.toLocalTime();
        LocalTime endTime = end.toLocalTime();
        WeeklyWindow containing = null;
        for (WeeklyWindow w : windowsThatDay) {
            if (w.day() == start.getDayOfWeek() && !startTime.isBefore(w.start()) && !endTime.isAfter(w.end())) {
                containing = w;
                break;
            }
        }
        if (containing == null) {
            return Optional.of("The mentor is not available at this time");
        }
        long offset = Duration.between(containing.start(), startTime).toMinutes();
        if (offset % containing.slotMinutes() != 0) {
            return Optional.of("Start time must match the mentor's slots (every " + containing.slotMinutes()
                    + " minutes from " + containing.start().format(HH_MM) + ")");
        }
        return Optional.empty();
    }

    /** The bookable slots of one window on one calendar date (each slot is slotMinutes long, back to back). */
    public static List<Interval> generateSlots(LocalDate date, WeeklyWindow window) {
        List<Interval> slots = new ArrayList<>();
        if (date.getDayOfWeek() != window.day()) {
            return slots;
        }
        int startMin = window.start().toSecondOfDay() / 60;
        int endMin = window.end().toSecondOfDay() / 60;
        for (int t = startMin; t + window.slotMinutes() <= endMin; t += window.slotMinutes()) {
            LocalDateTime s = date.atStartOfDay().plusMinutes(t);
            slots.add(new Interval(s, s.plusMinutes(window.slotMinutes())));
        }
        return slots;
    }

    public static boolean overlapsAny(Interval candidate, Collection<Interval> busy) {
        for (Interval b : busy) {
            if (candidate.overlaps(b)) {
                return true;
            }
        }
        return false;
    }

    /** Convenience for tests and callers that only know the weekday. */
    public static boolean isSameWeekday(LocalDate date, DayOfWeek day) {
        return date.getDayOfWeek() == day;
    }
}
