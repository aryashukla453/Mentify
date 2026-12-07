package com.mentify.repository;

import com.mentify.entity.Availability;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {

    /** All windows of a mentor profile (sorted by weekday in the service: the DB would sort the day names alphabetically). */
    List<Availability> findByMentorId(Long mentorProfileId);

    List<Availability> findByMentorIdAndActiveTrue(Long mentorProfileId);
}
