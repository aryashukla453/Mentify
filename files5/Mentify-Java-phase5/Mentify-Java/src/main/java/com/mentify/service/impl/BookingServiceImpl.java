package com.mentify.service.impl;

import com.mentify.dto.BookingRequestForm;
import com.mentify.dto.BookingView;
import com.mentify.entity.Booking;
import com.mentify.entity.MentorProfile;
import com.mentify.entity.MentorshipConnection;
import com.mentify.entity.User;
import com.mentify.entity.enums.BookingStatus;
import com.mentify.entity.enums.ConnectionStatus;
import com.mentify.entity.enums.RoleName;
import com.mentify.exception.BadRequestException;
import com.mentify.exception.ConflictException;
import com.mentify.exception.ForbiddenOperationException;
import com.mentify.exception.ResourceNotFoundException;
import com.mentify.mapper.SchedulingMapper;
import com.mentify.repository.AvailabilityRepository;
import com.mentify.repository.BookingRepository;
import com.mentify.repository.MentorProfileRepository;
import com.mentify.repository.MentorshipConnectionRepository;
import com.mentify.repository.UserRepository;
import com.mentify.scheduling.BookingPolicy;
import com.mentify.scheduling.SlotRules;
import com.mentify.scheduling.WeeklyWindow;
import com.mentify.service.BookingService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookings;
    private final MentorshipConnectionRepository connections;
    private final MentorProfileRepository mentorProfiles;
    private final AvailabilityRepository availability;
    private final UserRepository users;
    private final SchedulingMapper mapper;
    private final BookingPolicy policy;
    private final Clock clock;

    public BookingServiceImpl(BookingRepository bookings, MentorshipConnectionRepository connections,
                              MentorProfileRepository mentorProfiles, AvailabilityRepository availability,
                              UserRepository users, SchedulingMapper mapper, BookingPolicy policy, Clock clock) {
        this.bookings = bookings;
        this.connections = connections;
        this.mentorProfiles = mentorProfiles;
        this.availability = availability;
        this.users = users;
        this.mapper = mapper;
        this.policy = policy;
        this.clock = clock;
    }

    /**
     * READ_COMMITTED on purpose: MySQL's default (REPEATABLE READ) takes its snapshot at the first plain SELECT, i.e.
     * before this transaction waits for the mentor row lock, so the overlap check would not see a booking that another
     * request committed while we were waiting (verified on MySQL 8.0: two partially overlapping sessions were both saved).
     * With READ_COMMITTED the overlap query runs after the lock and sees the latest committed bookings.
     */
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingView request(Long menteeUserId, Long mentorProfileId, BookingRequestForm form) {
        User mentee = users.findById(menteeUserId).orElseThrow(() -> new ResourceNotFoundException("User", menteeUserId));
        if (mentee.getRole().getName() != RoleName.ROLE_MENTEE) {
            throw new ForbiddenOperationException("Only mentees can request sessions");
        }
        MentorProfile profile = mentorProfiles.findById(mentorProfileId)
                .filter(p -> p.getUser().isEnabled())
                .orElseThrow(() -> new ResourceNotFoundException("Mentor", mentorProfileId));
        Long mentorUserId = profile.getUser().getId();

        MentorshipConnection connection = connections.findByMentorIdAndMenteeId(mentorUserId, menteeUserId)
                .filter(c -> c.getStatus() == ConnectionStatus.ACCEPTED)
                .orElseThrow(() -> new ForbiddenOperationException(
                        "You can only book sessions with a mentor who has accepted your request"));
        if (form.getStartAt() == null || form.getDurationMinutes() == null) {
            throw new BadRequestException("Choose a start time and a duration");
        }
        LocalDateTime start = form.getStartAt();
        int duration = form.getDurationMinutes();
        LocalDateTime now = LocalDateTime.now(clock);

        // Serialise concurrent requests for this mentor: the row lock is held until this transaction ends.
        users.findByIdForUpdate(mentorUserId);

        List<WeeklyWindow> windows = availability.findByMentorIdAndActiveTrue(profile.getId()).stream()
                .map(AvailabilityServiceImpl::toWindow).toList();
        SlotRules.checkBooking(start, duration, now, policy, windows).ifPresent(msg -> {
            throw new BadRequestException(msg);
        });

        LocalDateTime end = start.plusMinutes(duration);
        if (!bookings.findOverlappingForMentor(mentorUserId, AvailabilityServiceImpl.ACTIVE, start, end).isEmpty()) {
            throw new ConflictException("That time is no longer available. Please choose another slot");
        }
        if (!bookings.findOverlappingForMentee(menteeUserId, AvailabilityServiceImpl.ACTIVE, start, end).isEmpty()) {
            throw new ConflictException("You already have a session at that time");
        }
        Booking booking = new Booking(connection, start, end, blankToNull(form.getTopic()));
        try {
            return mapper.toBookingView(bookings.saveAndFlush(booking), menteeUserId, now);
        } catch (DataIntegrityViolationException ex) {
            // last line of defence: UNIQUE(mentor_id, active_slot) from BookingSlotGuard
            throw new ConflictException("That time was just booked by someone else. Please choose another slot");
        }
    }

    @Override
    @Transactional
    public BookingView confirm(Long mentorUserId, Long bookingId) {
        Booking b = mentorOwned(mentorUserId, bookingId);
        requireStatus(b, BookingStatus.REQUESTED);
        LocalDateTime now = LocalDateTime.now(clock);
        if (!now.isBefore(b.getStartAt())) {
            throw new BadRequestException("This session time has already passed");
        }
        b.setStatus(BookingStatus.CONFIRMED);
        return mapper.toBookingView(b, mentorUserId, now);
    }

    @Override
    @Transactional
    public BookingView reject(Long mentorUserId, Long bookingId) {
        Booking b = mentorOwned(mentorUserId, bookingId);
        requireStatus(b, BookingStatus.REQUESTED);
        b.setStatus(BookingStatus.REJECTED);
        return mapper.toBookingView(b, mentorUserId, LocalDateTime.now(clock));
    }

    @Override
    @Transactional
    public BookingView cancel(Long userId, Long bookingId) {
        Booking b = load(bookingId);
        if (!b.isParticipant(userId)) {
            throw new ForbiddenOperationException("This session is not yours");
        }
        if (b.getStatus() != BookingStatus.REQUESTED && b.getStatus() != BookingStatus.CONFIRMED) {
            throw new ConflictException("This session is already " + b.getStatus().name().toLowerCase());
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (!now.isBefore(b.getStartAt())) {
            throw new BadRequestException("This session has already started and can no longer be cancelled");
        }
        b.setStatus(BookingStatus.CANCELLED);
        return mapper.toBookingView(b, userId, now);
    }

    @Override
    @Transactional
    public BookingView complete(Long mentorUserId, Long bookingId) {
        Booking b = mentorOwned(mentorUserId, bookingId);
        requireStatus(b, BookingStatus.CONFIRMED);
        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isBefore(b.getEndAt())) {
            throw new BadRequestException("A session can only be marked completed after it has ended");
        }
        b.setStatus(BookingStatus.COMPLETED);
        return mapper.toBookingView(b, mentorUserId, now);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingView> forMentee(Long menteeUserId) {
        LocalDateTime now = LocalDateTime.now(clock);
        return bookings.findByMenteeIdOrderByStartAtDesc(menteeUserId).stream()
                .map(b -> mapper.toBookingView(b, menteeUserId, now)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingView> forMentor(Long mentorUserId) {
        LocalDateTime now = LocalDateTime.now(clock);
        return bookings.findByMentorIdOrderByStartAtDesc(mentorUserId).stream()
                .map(b -> mapper.toBookingView(b, mentorUserId, now)).toList();
    }

    private Booking load(Long id) {
        return bookings.findById(id).orElseThrow(() -> new ResourceNotFoundException("Booking", id));
    }

    private Booking mentorOwned(Long mentorUserId, Long bookingId) {
        Booking b = load(bookingId);
        if (!b.getMentor().getId().equals(mentorUserId)) {
            throw new ForbiddenOperationException("This session was not requested from you");
        }
        return b;
    }

    private static void requireStatus(Booking b, BookingStatus expected) {
        if (b.getStatus() != expected) {
            throw new ConflictException("This session is already " + b.getStatus().name().toLowerCase());
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
