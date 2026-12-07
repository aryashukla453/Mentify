package com.mentify.service.impl;

import com.mentify.dto.AvailabilityForm;
import com.mentify.dto.AvailabilityView;
import com.mentify.dto.DaySlotsView;
import com.mentify.dto.SlotView;
import com.mentify.entity.Availability;
import com.mentify.entity.Booking;
import com.mentify.entity.MentorProfile;
import com.mentify.entity.enums.BookingStatus;
import com.mentify.exception.BadRequestException;
import com.mentify.exception.ForbiddenOperationException;
import com.mentify.exception.ResourceNotFoundException;
import com.mentify.mapper.SchedulingMapper;
import com.mentify.repository.AvailabilityRepository;
import com.mentify.repository.BookingRepository;
import com.mentify.repository.MentorProfileRepository;
import com.mentify.scheduling.BookingPolicy;
import com.mentify.scheduling.Interval;
import com.mentify.scheduling.SlotRules;
import com.mentify.scheduling.WeeklyWindow;
import com.mentify.service.AvailabilityService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityServiceImpl implements AvailabilityService {

    static final Set<BookingStatus> ACTIVE = EnumSet.of(BookingStatus.REQUESTED, BookingStatus.CONFIRMED);
    private static final int MAX_WINDOWS = 30;

    private final AvailabilityRepository availabilityRepository;
    private final MentorProfileRepository mentorProfiles;
    private final BookingRepository bookings;
    private final SchedulingMapper mapper;
    private final BookingPolicy policy;
    private final Clock clock;

    public AvailabilityServiceImpl(AvailabilityRepository availabilityRepository, MentorProfileRepository mentorProfiles,
                                   BookingRepository bookings, SchedulingMapper mapper, BookingPolicy policy, Clock clock) {
        this.availabilityRepository = availabilityRepository;
        this.mentorProfiles = mentorProfiles;
        this.bookings = bookings;
        this.mapper = mapper;
        this.policy = policy;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvailabilityView> listOwn(Long mentorUserId) {
        return mentorProfiles.findByUserId(mentorUserId)
                .map(p -> sorted(availabilityRepository.findByMentorId(p.getId())).stream()
                        .map(mapper::toAvailabilityView).toList())
                .orElse(List.of());
    }

    @Override
    @Transactional
    public AvailabilityView add(Long mentorUserId, AvailabilityForm form) {
        MentorProfile profile = mentorProfiles.findByUserId(mentorUserId)
                .orElseThrow(() -> new BadRequestException("Create your mentor profile before adding availability"));
        List<Availability> all = availabilityRepository.findByMentorId(profile.getId());
        if (all.size() >= MAX_WINDOWS) {
            throw new BadRequestException("You can have at most " + MAX_WINDOWS + " availability windows");
        }
        List<WeeklyWindow> sameDay = all.stream()
                .filter(a -> a.isActive() && a.getDayOfWeek() == form.getDayOfWeek())
                .map(AvailabilityServiceImpl::toWindow).toList();
        SlotRules.checkNewWindow(form.getStartTime(), form.getEndTime(), form.getSlotMinutes(),
                policy.allowedDurations(), sameDay).ifPresent(msg -> {
                    throw new BadRequestException(msg);
                });
        Availability a = new Availability(form.getDayOfWeek(), form.getStartTime(), form.getEndTime(), form.getSlotMinutes());
        a.setMentor(profile);
        return mapper.toAvailabilityView(availabilityRepository.save(a));
    }

    @Override
    @Transactional
    public void remove(Long mentorUserId, Long availabilityId) {
        availabilityRepository.delete(owned(mentorUserId, availabilityId));
    }

    @Override
    @Transactional
    public AvailabilityView setActive(Long mentorUserId, Long availabilityId, boolean active) {
        Availability a = owned(mentorUserId, availabilityId);
        if (active && !a.isActive()) {
            // re-activating must not create an overlap with another active window of the same day
            List<WeeklyWindow> others = availabilityRepository.findByMentorId(a.getMentor().getId()).stream()
                    .filter(o -> o.isActive() && !o.getId().equals(a.getId()) && o.getDayOfWeek() == a.getDayOfWeek())
                    .map(AvailabilityServiceImpl::toWindow).toList();
            SlotRules.checkNewWindow(a.getStartTime(), a.getEndTime(), a.getSlotMinutes(), policy.allowedDurations(), others)
                    .ifPresent(msg -> {
                        throw new BadRequestException(msg);
                    });
        }
        a.setActive(active);
        return mapper.toAvailabilityView(a);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DaySlotsView> slotsFor(Long mentorProfileId) {
        MentorProfile profile = mentorProfiles.findById(mentorProfileId)
                .filter(p -> p.getUser().isEnabled())
                .orElseThrow(() -> new ResourceNotFoundException("Mentor", mentorProfileId));
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        LocalDateTime horizonEnd = today.plusDays(policy.slotHorizonDays()).atStartOfDay();
        LocalDateTime earliest = now.plusMinutes(policy.minLeadMinutes());

        List<WeeklyWindow> windows = availabilityRepository.findByMentorIdAndActiveTrue(profile.getId()).stream()
                .sorted(Comparator.comparing(Availability::getStartTime)).map(AvailabilityServiceImpl::toWindow).toList();
        List<Interval> busy = new ArrayList<>();
        for (Booking b : bookings.findOverlappingForMentor(profile.getUser().getId(), ACTIVE, now, horizonEnd)) {
            busy.add(new Interval(b.getStartAt(), b.getEndAt()));
        }

        List<DaySlotsView> days = new ArrayList<>();
        for (int i = 0; i < policy.slotHorizonDays(); i++) {
            LocalDate date = today.plusDays(i);
            List<SlotView> free = new ArrayList<>();
            for (WeeklyWindow w : windows) {
                for (Interval slot : SlotRules.generateSlots(date, w)) {
                    if (!slot.start().isBefore(earliest) && !SlotRules.overlapsAny(slot, busy)) {
                        free.add(new SlotView(slot.start().toString(), slot.start().format(SchedulingMapper.TIME),
                                slot.end().format(SchedulingMapper.TIME), w.slotMinutes()));
                    }
                }
            }
            if (!free.isEmpty()) {
                days.add(new DaySlotsView(date.format(SchedulingMapper.DATE), free));
            }
        }
        return days;
    }

    private Availability owned(Long mentorUserId, Long availabilityId) {
        Availability a = availabilityRepository.findById(availabilityId)
                .orElseThrow(() -> new ResourceNotFoundException("Availability", availabilityId));
        if (!a.getMentor().getUser().getId().equals(mentorUserId)) {
            throw new ForbiddenOperationException("This availability window is not yours");
        }
        return a;
    }

    private static List<Availability> sorted(List<Availability> list) {
        return list.stream().sorted(Comparator.comparing(Availability::getDayOfWeek)
                .thenComparing(Availability::getStartTime)).toList();
    }

    static WeeklyWindow toWindow(Availability a) {
        return new WeeklyWindow(a.getDayOfWeek(), a.getStartTime(), a.getEndTime(), a.getSlotMinutes());
    }
}
