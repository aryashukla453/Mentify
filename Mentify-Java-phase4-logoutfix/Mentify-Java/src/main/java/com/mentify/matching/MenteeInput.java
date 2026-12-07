package com.mentify.matching;

import com.mentify.entity.enums.EducationLevel;
import java.util.Set;

/** The mentee data the engine needs (plain values, no JPA entities). Names of skills are compared case-insensitively. */
public record MenteeInput(
        Set<String> skills,
        Set<String> interests,
        Long targetCategoryId,
        Long departmentId,
        EducationLevel educationLevel) {

    /** True if at least one input other than education level is available, i.e. a meaningful match can be computed. */
    public boolean hasMatchingInputs() {
        return !skills.isEmpty() || !interests.isEmpty() || targetCategoryId != null || departmentId != null;
    }
}
