package com.mentify.repository;

import com.mentify.entity.MentorProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MentorProfileRepository
        extends JpaRepository<MentorProfile, Long>, JpaSpecificationExecutor<MentorProfile> {

    Optional<MentorProfile> findByUserId(Long userId);

    /** Candidates for recommendations: mentors who are open to new mentees and whose account is active. */
    List<MentorProfile> findByAcceptingRequestsTrueAndUserEnabledTrue();
}
