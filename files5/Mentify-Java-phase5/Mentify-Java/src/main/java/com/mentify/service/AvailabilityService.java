package com.mentify.service;

import com.mentify.dto.AvailabilityForm;
import com.mentify.dto.AvailabilityView;
import com.mentify.dto.DaySlotsView;
import java.util.List;

public interface AvailabilityService {

    /** The logged-in mentor's own windows, Monday first. */
    List<AvailabilityView> listOwn(Long mentorUserId);

    /** Adds a weekly window to the logged-in mentor's own profile. Throws BadRequestException for invalid or overlapping windows. */
    AvailabilityView add(Long mentorUserId, AvailabilityForm form);

    /** Deletes an own window. Existing bookings are not touched. Another mentor's window gives ForbiddenOperationException. */
    void remove(Long mentorUserId, Long availabilityId);

    AvailabilityView setActive(Long mentorUserId, Long availabilityId, boolean active);

    /** Free slots of a mentor for the next days (booked, past and too-soon slots are left out). */
    List<DaySlotsView> slotsFor(Long mentorProfileId);
}
