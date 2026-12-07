package com.mentify.repository;

import com.mentify.entity.CareerAssessment;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CareerAssessmentRepository extends JpaRepository<CareerAssessment, Long> {
    Optional<CareerAssessment> findByMenteeProfileId(Long menteeProfileId);
}
