package com.mentify.repository;

import com.mentify.entity.MentorProfile;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MentorProfileRepository extends JpaRepository<MentorProfile, Long> {
    Optional<MentorProfile> findByUserId(Long userId);
}
