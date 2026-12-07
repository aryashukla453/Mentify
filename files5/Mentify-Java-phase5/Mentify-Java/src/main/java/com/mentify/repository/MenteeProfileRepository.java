package com.mentify.repository;

import com.mentify.entity.MenteeProfile;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MenteeProfileRepository extends JpaRepository<MenteeProfile, Long> {
    Optional<MenteeProfile> findByUserId(Long userId);
}
