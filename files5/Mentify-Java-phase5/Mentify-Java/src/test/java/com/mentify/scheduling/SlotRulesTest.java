package com.mentify.scheduling;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Pure unit tests (no Spring, no database) of the date/time rules for availability and bookings. */
class SlotRulesTest {

    private final BookingPolicy policy = new BookingPolicy(60, 60, List.of(30, 45, 60, 90), 14);
    private final LocalDateTime now = LocalDateTime.of(2026, 12, 7, 9, 0); // a Monday
    private final LocalDateTime nextMonday10 = LocalDateTime.of(2026, 12, 14, 10, 0);
    private final WeeklyWindow monday = new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(13, 0), 60);

    private Optional<String> check(LocalDateTime start, int minutes, WeeklyWindow... windows) {
        return SlotRules.checkBooking(start, minutes, now, policy, List.of(windows));
    }

    @Test
    void validBookingsInsideTheWindowAreAccepted() {
        assertThat(check(nextMonday10, 60, monday)).isEmpty();
        assertThat(check(nextMonday10.plusHours(1), 90, monday)).isEmpty(); // 11:00-12:30
        assertThat(check(nextMonday10.plusHours(2), 60, monday)).isEmpty(); // last slot 12:00-13:00
    }

    @Test
    void bookingMustFitInsideTheWindow() {
        assertThat(check(nextMonday10.plusHours(2), 90, monday)).isPresent();   // would end 13:30
        assertThat(check(nextMonday10.minusHours(1), 60, monday)).isPresent();  // starts 09:00, before the window
    }

    @Test
    void durationMustBeOneOfTheAllowedValues() {
        assertThat(check(nextMonday10, 50, monday).orElseThrow()).startsWith("Duration must be one of");
        assertThat(check(nextMonday10, 0, monday)).isPresent();
        assertThat(check(nextMonday10, 600, monday)).isPresent();
    }

    @Test
    void startMustBeOnTheMentorsSlotGrid() {
        assertThat(check(nextMonday10.plusMinutes(30), 60, monday).orElseThrow()).startsWith("Start time must match");
    }

    @Test
    void pastTooSoonAndTooFarAreRejected() {
        assertThat(check(now.minusDays(1), 60, monday).orElseThrow()).isEqualTo("The session start is in the past");
        assertThat(check(now.plusMinutes(30), 60, monday).orElseThrow()).startsWith("Sessions must be booked at least");
        assertThat(check(now.plusDays(61).withHour(10), 60, monday).orElseThrow()).startsWith("Sessions can be booked at most");
    }

    @Test
    void wrongWeekdayNoWindowsAndMissingStartAreRejected() {
        assertThat(check(nextMonday10.plusDays(1), 60, monday).orElseThrow()).isEqualTo("The mentor is not available at this time");
        assertThat(check(nextMonday10, 60).orElseThrow()).isEqualTo("The mentor is not available at this time");
        assertThat(check(null, 60, monday)).isPresent();
    }

    @Test
    void secondsAndMidnightCrossingAreRejected() {
        assertThat(check(nextMonday10.withSecond(5), 60, monday).orElseThrow()).isEqualTo("Start time must be a whole minute");
        WeeklyWindow late = new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(22, 30), LocalTime.of(23, 59), 30);
        assertThat(check(LocalDateTime.of(2026, 12, 14, 23, 30), 60, late)).isPresent();
    }

    @Test
    void newWindowsAreValidated() {
        List<Integer> allowed = policy.allowedDurations();
        assertThat(SlotRules.checkNewWindow(LocalTime.of(9, 0), LocalTime.of(12, 0), 60, allowed, List.of())).isEmpty();
        assertThat(SlotRules.checkNewWindow(LocalTime.of(12, 0), LocalTime.of(12, 0), 60, allowed, List.of()).orElseThrow())
                .isEqualTo("End time must be after start time");
        assertThat(SlotRules.checkNewWindow(LocalTime.of(9, 0), LocalTime.of(12, 0), 20, allowed, List.of()).orElseThrow())
                .startsWith("Slot length");
        assertThat(SlotRules.checkNewWindow(LocalTime.of(9, 0), LocalTime.of(9, 30), 60, allowed, List.of()).orElseThrow())
                .startsWith("The window must be at least one slot");
        assertThat(SlotRules.checkNewWindow(null, LocalTime.of(9, 30), 30, allowed, List.of())).isPresent();
    }

    @Test
    void overlappingWindowsAreRejectedButTouchingOnesAreFine() {
        List<Integer> allowed = policy.allowedDurations();
        assertThat(SlotRules.checkNewWindow(LocalTime.of(12, 0), LocalTime.of(14, 0), 60, allowed, List.of(monday)).orElseThrow())
                .startsWith("This window overlaps");
        assertThat(SlotRules.checkNewWindow(LocalTime.of(13, 0), LocalTime.of(14, 0), 60, allowed, List.of(monday))).isEmpty();
    }

    @Test
    void slotsAreGeneratedBackToBackInsideTheWindow() {
        LocalDate monday14 = LocalDate.of(2026, 12, 14);
        List<Interval> slots = SlotRules.generateSlots(monday14, monday);
        assertThat(slots).hasSize(3);
        assertThat(slots.get(0).start()).isEqualTo(LocalDateTime.of(2026, 12, 14, 10, 0));
        assertThat(slots.get(2).end()).isEqualTo(LocalDateTime.of(2026, 12, 14, 13, 0));
        assertThat(SlotRules.generateSlots(monday14, new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(13, 0), 90))).hasSize(2);
        assertThat(SlotRules.generateSlots(LocalDate.of(2026, 12, 15), monday)).isEmpty(); // a Tuesday
    }

    @Test
    void aWindowEndingJustBeforeMidnightDoesNotWrapAround() {
        WeeklyWindow late = new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(22, 30), LocalTime.of(23, 59), 30);
        List<Interval> slots = SlotRules.generateSlots(LocalDate.of(2026, 12, 14), late);
        assertThat(slots.get(slots.size() - 1).end()).isEqualTo(LocalDateTime.of(2026, 12, 14, 23, 30));
    }

    @Test
    void intervalsOverlapOnlyWhenTheyShareTime() {
        Interval a = new Interval(nextMonday10, nextMonday10.plusHours(1));
        assertThat(a.overlaps(a)).isTrue();
        assertThat(a.overlaps(new Interval(nextMonday10.plusHours(1), nextMonday10.plusHours(2)))).isFalse(); // touching
        assertThat(a.overlaps(new Interval(nextMonday10.minusHours(1), nextMonday10))).isFalse();
        assertThat(a.overlaps(new Interval(nextMonday10.plusMinutes(30), nextMonday10.plusMinutes(90)))).isTrue();
        assertThat(a.overlaps(new Interval(nextMonday10.plusMinutes(10), nextMonday10.plusMinutes(20)))).isTrue();
        assertThat(SlotRules.overlapsAny(a, List.of(new Interval(nextMonday10.minusHours(3), nextMonday10.minusHours(2)),
                new Interval(nextMonday10.plusMinutes(59), nextMonday10.plusHours(3))))).isTrue();
        assertThat(SlotRules.overlapsAny(a, List.of())).isFalse();
    }
}
