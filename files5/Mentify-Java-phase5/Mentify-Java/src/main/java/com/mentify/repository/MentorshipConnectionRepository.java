package com.mentify.repository;

import com.mentify.entity.MentorshipConnection;
import com.mentify.entity.enums.ConnectionStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MentorshipConnectionRepository extends JpaRepository<MentorshipConnection, Long> {
    Optional<MentorshipConnection> findByMentorIdAndMenteeId(Long mentorId, Long menteeId);

    List<MentorshipConnection> findByMentorIdOrderByCreatedAtDesc(Long mentorUserId);

    List<MentorshipConnection> findByMenteeIdOrderByCreatedAtDesc(Long menteeUserId);

    long countByMentorIdAndStatus(Long mentorUserId, ConnectionStatus status);
}
