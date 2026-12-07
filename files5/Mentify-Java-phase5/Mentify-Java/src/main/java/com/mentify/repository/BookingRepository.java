package com.mentify.repository;

import com.mentify.entity.Booking;
import com.mentify.entity.enums.BookingStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByMentorIdOrderByStartAtDesc(Long mentorUserId);

    List<Booking> findByMenteeIdOrderByStartAtDesc(Long menteeUserId);

    /** Bookings of this mentor in one of the given statuses that overlap [from, to). Touching intervals do not overlap. */
    @Query("select b from Booking b where b.mentor.id = :userId and b.status in :statuses "
            + "and b.startAt < :to and b.endAt > :from")
    List<Booking> findOverlappingForMentor(@Param("userId") Long mentorUserId,
                                           @Param("statuses") Collection<BookingStatus> statuses,
                                           @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** Same overlap rule for a mentee, so one person cannot attend two sessions at once. */
    @Query("select b from Booking b where b.mentee.id = :userId and b.status in :statuses "
            + "and b.startAt < :to and b.endAt > :from")
    List<Booking> findOverlappingForMentee(@Param("userId") Long menteeUserId,
                                           @Param("statuses") Collection<BookingStatus> statuses,
                                           @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
