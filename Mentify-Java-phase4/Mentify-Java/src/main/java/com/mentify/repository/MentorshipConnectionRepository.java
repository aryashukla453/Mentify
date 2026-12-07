package com.mentify.repository;

import com.mentify.entity.MentorshipConnection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MentorshipConnectionRepository extends JpaRepository<MentorshipConnection, Long> {
    Optional<MentorshipConnection> findByMentorIdAndMenteeId(Long mentorId, Long menteeId);
}
