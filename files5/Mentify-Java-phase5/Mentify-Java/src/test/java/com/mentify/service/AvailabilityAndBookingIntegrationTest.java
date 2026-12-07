package com.mentify.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mentify.dto.AvailabilityForm;
import com.mentify.dto.AvailabilityView;
import com.mentify.dto.BookingRequestForm;
import com.mentify.dto.BookingView;
import com.mentify.dto.DaySlotsView;
import com.mentify.entity.Booking;
import com.mentify.entity.MentorshipConnection;
import com.mentify.entity.User;
import com.mentify.entity.enums.BookingStatus;
import com.mentify.entity.enums.RoleName;
import com.mentify.exception.BadRequestException;
import com.mentify.exception.ConflictException;
import com.mentify.exception.ForbiddenOperationException;
import com.mentify.repository.AvailabilityRepository;
import com.mentify.repository.BookingRepository;
import com.mentify.repository.MentorshipConnectionRepository;
import com.mentify.support.TestFixtures;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Availability windows, free-slot listing and session booking against the real context and H2.
 * Dates are relative to "today" (application clock): the mentor works on the weekday of today + 3 days, 09:00-13:00, 60-minute slots.
 * (The MySQL-only BookingSlotGuard is disabled in tests; overlap rules are enforced by BookingService itself.)
 */
@SpringBootTest
@ActiveProfiles("test")
class AvailabilityAndBookingIntegrationTest {

    @Autowired private AvailabilityService availabilityService;
    @Autowired private BookingService bookingService;
    @Autowired private ConnectionService connectionService;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private AvailabilityRepository availabilityRepository;
    @Autowired private MentorshipConnectionRepository connectionRepository;
    @Autowired private TestFixtures fixtures;

    private User mentor;
    private User mentee;
    private Long profileId;
    private LocalDate day;

    @BeforeEach
    void setUp() {
        day = fixtures.futureDate(3);
        mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        mentee = fixtures.user("s@example.com", "Sam Student", RoleName.ROLE_MENTEE, true);
        profileId = fixtures.profileId(mentor);
        fixtures.addWindow(mentor, day, 9, 13, 60);
        fixtures.connect(mentee, mentor);
    }

    @AfterEach
    void cleanUp() {
        fixtures.cleanUp();
    }

    private static BookingRequestForm form(LocalDateTime start, int minutes) {
        BookingRequestForm f = new BookingRequestForm();
        f.setStartAt(start);
        f.setDurationMinutes(minutes);
        f.setTopic("  Career advice ");
        return f;
    }

    private LocalDateTime at(int hour, int minute) {
        return day.atTime(hour, minute);
    }

    // ---------- availability ----------

    @Test
    void mentorManagesOwnWindowsSortedByWeekday() {
        fixtures.addWindow(mentor, day.plusDays(1), 14, 16, 30);
        List<AvailabilityView> windows = availabilityService.listOwn(mentor.getId());
        assertThat(windows).hasSize(2);
        assertThat(windows).extracting(AvailabilityView::getDayOfWeek).isSortedAccordingTo(
                java.util.Comparator.comparing(DayOfWeek::valueOf));
        AvailabilityView w = windows.stream().filter(v -> v.getSlotMinutes() == 60).findFirst().orElseThrow();
        assertThat(w.getStartTime()).isEqualTo("09:00");
        assertThat(w.getEndTime()).isEqualTo("13:00");
        assertThat(w.isActive()).isTrue();
    }

    @Test
    void invalidAndOverlappingWindowsAreRejected() {
        AvailabilityForm overlap = windowForm(day, 12, 15, 60);
        assertThatThrownBy(() -> availabilityService.add(mentor.getId(), overlap))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("overlaps");
        assertThatThrownBy(() -> availabilityService.add(mentor.getId(), windowForm(day.plusDays(1), 15, 15, 60)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("End time");
        assertThatThrownBy(() -> availabilityService.add(mentor.getId(), windowForm(day.plusDays(1), 10, 12, 20)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Slot length");
        assertThatThrownBy(() -> availabilityService.add(mentor.getId(), windowForm(day.plusDays(1), 10, 11, 90)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("at least one slot");
        assertThat(availabilityRepository.count()).isEqualTo(1);
    }

    @Test
    void aMentorWithoutProfileCannotAddAvailabilityAndOthersCannotTouchMyWindows() {
        User noProfile = fixtures.user("np@example.com", RoleName.ROLE_MENTOR);
        assertThatThrownBy(() -> availabilityService.add(noProfile.getId(), windowForm(day, 9, 10, 60)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("profile");

        User otherMentor = fixtures.mentorWithProfile("m2@example.com", "Other Mentor", true);
        Long windowId = availabilityService.listOwn(mentor.getId()).get(0).getId();
        assertThatThrownBy(() -> availabilityService.remove(otherMentor.getId(), windowId)).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> availabilityService.setActive(otherMentor.getId(), windowId, false)).isInstanceOf(ForbiddenOperationException.class);
        assertThat(availabilityRepository.count()).isEqualTo(1);
    }

    @Test
    void windowsCanBeSwitchedOffAndOnAndDeleted() {
        Long windowId = availabilityService.listOwn(mentor.getId()).get(0).getId();
        assertThat(availabilityService.setActive(mentor.getId(), windowId, false).isActive()).isFalse();
        assertThat(availabilityService.slotsFor(profileId)).isEmpty();

        // a new active window now fits in the freed time; switching the old one back on would overlap it
        fixtures.addWindow(mentor, day, 10, 12, 60);
        assertThatThrownBy(() -> availabilityService.setActive(mentor.getId(), windowId, true))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("overlaps");

        availabilityService.remove(mentor.getId(), windowId);
        assertThat(availabilityService.listOwn(mentor.getId())).hasSize(1);
    }

    @Test
    void menteesSeeOnlyFreeFutureSlots() {
        List<DaySlotsView> days = availabilityService.slotsFor(profileId);
        DaySlotsView target = days.stream()
                .filter(d -> d.getSlots().get(0).getValue().startsWith(day.toString())).findFirst().orElseThrow();
        assertThat(target.getSlots()).extracting(s -> s.getStartTime()).containsExactly("09:00", "10:00", "11:00", "12:00");
        assertThat(target.getSlots().get(0).getValue()).isEqualTo(at(9, 0).toString());

        bookingService.request(mentee.getId(), profileId, form(at(10, 0), 60));
        DaySlotsView after = availabilityService.slotsFor(profileId).stream()
                .filter(d -> d.getSlots().get(0).getValue().startsWith(day.toString())).findFirst().orElseThrow();
        assertThat(after.getSlots()).extracting(s -> s.getStartTime()).containsExactly("09:00", "11:00", "12:00");
    }

    // ---------- booking: success path ----------

    @Test
    void menteeRequestsASessionAndMentorConfirmsIt() {
        BookingView requested = bookingService.request(mentee.getId(), profileId, form(at(10, 0), 60));
        assertThat(requested.getStatus()).isEqualTo("REQUESTED");
        assertThat(requested.getCounterpartName()).isEqualTo("Mia Mentor");
        assertThat(requested.getStartTime()).isEqualTo("10:00");
        assertThat(requested.getEndTime()).isEqualTo("11:00");
        assertThat(requested.getDurationMinutes()).isEqualTo(60);
        assertThat(requested.getTopic()).isEqualTo("Career advice");
        assertThat(requested.isCanCancel()).isTrue();
        assertThat(requested.isCanConfirm()).isFalse(); // only the mentor confirms

        BookingView mentorsView = bookingService.forMentor(mentor.getId()).get(0);
        assertThat(mentorsView.getCounterpartName()).isEqualTo("Sam Student");
        assertThat(mentorsView.isCanConfirm()).isTrue();
        assertThat(mentorsView.isCanReject()).isTrue();

        BookingView confirmed = bookingService.confirm(mentor.getId(), requested.getId());
        assertThat(confirmed.getStatus()).isEqualTo("CONFIRMED");
        assertThat(bookingService.forMentee(mentee.getId())).hasSize(1);
        assertThatThrownBy(() -> bookingService.confirm(mentor.getId(), requested.getId())).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> bookingService.reject(mentor.getId(), requested.getId())).isInstanceOf(ConflictException.class);
    }

    @Test
    void jitsiRoomIsGeneratedOncePerBooking() {
        BookingView v = bookingService.request(mentee.getId(), profileId, form(at(9, 0), 60));
        Booking saved = bookingRepository.findById(v.getId()).orElseThrow();
        assertThat(saved.getJitsiRoomId()).startsWith("mentify-").hasSizeGreaterThan(20);
    }

    // ---------- booking: validation ----------

    @Test
    void sessionsOutsideAvailabilityOrWithBadDurationsAreRejected() {
        assertThatThrownBy(() -> bookingService.request(mentee.getId(), profileId, form(at(14, 0), 60)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("not available");
        assertThatThrownBy(() -> bookingService.request(mentee.getId(), profileId, form(at(12, 0), 90)))
                .isInstanceOf(BadRequestException.class); // would end at 13:30, after the window
        assertThatThrownBy(() -> bookingService.request(mentee.getId(), profileId, form(at(10, 30), 60)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("match the mentor's slots");
        assertThatThrownBy(() -> bookingService.request(mentee.getId(), profileId, form(at(10, 0), 50)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Duration");
        assertThatThrownBy(() -> bookingService.request(mentee.getId(), profileId,
                form(day.plusDays(1).atTime(10, 0), 60))).isInstanceOf(BadRequestException.class); // other weekday
        assertThat(bookingRepository.count()).isZero();
    }

    @Test
    void pastAndTooDistantStartsAreRejected() {
        LocalDateTime lastWeek = day.minusDays(7).atTime(10, 0);
        LocalDateTime farFuture = day.plusWeeks(14).atTime(10, 0); // same weekday, about 3 months ahead
        assertThatThrownBy(() -> bookingService.request(mentee.getId(), profileId, form(lastWeek, 60)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("past");
        assertThatThrownBy(() -> bookingService.request(mentee.getId(), profileId, form(farFuture, 60)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("ahead");
        assertThat(bookingRepository.count()).isZero();
    }

    @Test
    void anInactiveWindowCannotBeBooked() {
        availabilityService.setActive(mentor.getId(), availabilityService.listOwn(mentor.getId()).get(0).getId(), false);
        assertThatThrownBy(() -> bookingService.request(mentee.getId(), profileId, form(at(10, 0), 60)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("not available");
    }

    // ---------- booking: connection rules ----------

    @Test
    void bookingNeedsAnAcceptedConnection() {
        User stranger = fixtures.user("stranger@example.com", RoleName.ROLE_MENTEE);
        assertThatThrownBy(() -> bookingService.request(stranger.getId(), profileId, form(at(10, 0), 60)))
                .isInstanceOf(ForbiddenOperationException.class);

        User pending = fixtures.user("pending@example.com", RoleName.ROLE_MENTEE);
        // a request that the mentor has not accepted yet is not enough
        connectionService.request(pending.getId(), profileId, null);
        assertThatThrownBy(() -> bookingService.request(pending.getId(), profileId, form(at(10, 0), 60)))
                .isInstanceOf(ForbiddenOperationException.class);

        assertThatThrownBy(() -> bookingService.request(mentor.getId(), profileId, form(at(10, 0), 60)))
                .isInstanceOf(ForbiddenOperationException.class); // mentors cannot request sessions
        assertThat(bookingRepository.count()).isZero();
    }

    // ---------- booking: overlaps ----------

    @Test
    void overlappingSessionsWithTheSameMentorAreRejected() {
        User other = fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        fixtures.connect(other, mentor);
        bookingService.request(mentee.getId(), profileId, form(at(10, 0), 60));

        assertThatThrownBy(() -> bookingService.request(other.getId(), profileId, form(at(10, 0), 60)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("no longer available");
        assertThatThrownBy(() -> bookingService.request(other.getId(), profileId, form(at(9, 0), 90)))
                .isInstanceOf(ConflictException.class); // 09:00-10:30 overlaps 10:00-11:00
        assertThatThrownBy(() -> bookingService.request(other.getId(), profileId, form(at(10, 0), 30)))
                .isInstanceOf(ConflictException.class); // inside the booked hour

        // touching sessions are fine: 09:00-10:00 and 11:00-12:00 around the booked 10:00-11:00
        bookingService.request(other.getId(), profileId, form(at(9, 0), 60));
        bookingService.request(other.getId(), profileId, form(at(11, 0), 60));
        assertThat(bookingRepository.count()).isEqualTo(3);
    }

    @Test
    void aMenteeCannotHaveTwoSessionsAtTheSameTime() {
        User otherMentor = fixtures.mentorWithProfile("m2@example.com", "Other Mentor", true);
        fixtures.addWindow(otherMentor, day, 9, 13, 60);
        fixtures.connect(mentee, otherMentor);

        bookingService.request(mentee.getId(), profileId, form(at(10, 0), 60));
        assertThatThrownBy(() -> bookingService.request(mentee.getId(), fixtures.profileId(otherMentor), form(at(10, 0), 60)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("already have a session");
    }

    @Test
    void cancelledAndRejectedSessionsFreeTheSlot() {
        User other = fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        fixtures.connect(other, mentor);
        BookingView first = bookingService.request(mentee.getId(), profileId, form(at(10, 0), 60));

        assertThat(bookingService.cancel(mentee.getId(), first.getId()).getStatus()).isEqualTo("CANCELLED");
        BookingView second = bookingService.request(other.getId(), profileId, form(at(10, 0), 60));
        assertThat(bookingService.reject(mentor.getId(), second.getId()).getStatus()).isEqualTo("REJECTED");
        BookingView third = bookingService.request(mentee.getId(), profileId, form(at(10, 0), 60));
        assertThat(third.getStatus()).isEqualTo("REQUESTED");
        assertThat(bookingRepository.count()).isEqualTo(3);
    }

    // ---------- booking: ownership and lifecycle ----------

    @Test
    void onlyParticipantsMayCancelAndOnlyTheMentorMayConfirmRejectOrComplete() {
        User otherMentor = fixtures.mentorWithProfile("m2@example.com", "Other Mentor", true);
        User otherMentee = fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        BookingView b = bookingService.request(mentee.getId(), profileId, form(at(10, 0), 60));

        assertThatThrownBy(() -> bookingService.cancel(otherMentee.getId(), b.getId())).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> bookingService.cancel(otherMentor.getId(), b.getId())).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> bookingService.confirm(otherMentor.getId(), b.getId())).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> bookingService.confirm(mentee.getId(), b.getId())).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> bookingService.reject(mentee.getId(), b.getId())).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> bookingService.complete(mentee.getId(), b.getId())).isInstanceOf(ForbiddenOperationException.class);
        assertThat(bookingRepository.findById(b.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.REQUESTED);
        assertThat(bookingService.forMentee(otherMentee.getId())).isEmpty();
        assertThat(bookingService.forMentor(otherMentor.getId())).isEmpty();
    }

    @Test
    void mentorCanCancelAConfirmedSessionAndCancelledSessionsStayCancelled() {
        BookingView b = bookingService.request(mentee.getId(), profileId, form(at(10, 0), 60));
        bookingService.confirm(mentor.getId(), b.getId());
        assertThat(bookingService.cancel(mentor.getId(), b.getId()).getStatus()).isEqualTo("CANCELLED");
        assertThatThrownBy(() -> bookingService.cancel(mentee.getId(), b.getId())).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> bookingService.confirm(mentor.getId(), b.getId())).isInstanceOf(ConflictException.class);
    }

    @Test
    void sessionsThatAlreadyStartedCannotBeCancelledAndCompletionNeedsTheEndToHavePassed() {
        MentorshipConnection connection = connectionRepository.findByMentorIdAndMenteeId(mentor.getId(), mentee.getId()).orElseThrow();
        LocalDateTime now = fixtures.now();

        // a confirmed session that ended an hour ago
        Booking past = new Booking(connection, now.minusHours(2), now.minusHours(1), "past");
        past.setStatus(BookingStatus.CONFIRMED);
        past = bookingRepository.save(past);
        Long pastId = past.getId();
        assertThatThrownBy(() -> bookingService.cancel(mentee.getId(), pastId)).isInstanceOf(BadRequestException.class);
        assertThat(bookingService.complete(mentor.getId(), pastId).getStatus()).isEqualTo("COMPLETED");
        assertThatThrownBy(() -> bookingService.complete(mentor.getId(), pastId)).isInstanceOf(ConflictException.class);

        // a confirmed session that is still in the future cannot be completed yet
        BookingView future = bookingService.request(mentee.getId(), profileId, form(at(10, 0), 60));
        bookingService.confirm(mentor.getId(), future.getId());
        assertThatThrownBy(() -> bookingService.complete(mentor.getId(), future.getId()))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("after it has ended");
    }

    @Test
    void aRequestedSessionWhoseTimeHasPassedCannotBeConfirmed() {
        MentorshipConnection connection = connectionRepository.findByMentorIdAndMenteeId(mentor.getId(), mentee.getId()).orElseThrow();
        LocalDateTime now = fixtures.now();
        Booking stale = bookingRepository.save(new Booking(connection, now.minusHours(2), now.minusHours(1), "stale"));
        assertThatThrownBy(() -> bookingService.confirm(mentor.getId(), stale.getId()))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("passed");
    }

    private AvailabilityForm windowForm(LocalDate date, int from, int to, int slot) {
        AvailabilityForm f = new AvailabilityForm();
        f.setDayOfWeek(date.getDayOfWeek());
        f.setStartTime(LocalTime.of(from, 0));
        f.setEndTime(LocalTime.of(to, 0));
        f.setSlotMinutes(slot);
        return f;
    }
}
