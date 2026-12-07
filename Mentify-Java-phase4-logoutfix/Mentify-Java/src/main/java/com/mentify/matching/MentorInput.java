package com.mentify.matching;

import java.util.Set;

/** The mentor data the engine needs. */
public record MentorInput(
        Long profileId,
        Set<String> skills,
        Long categoryId,
        String categoryName,
        Long departmentId,
        String departmentName,
        int yearsExperience) {
}
