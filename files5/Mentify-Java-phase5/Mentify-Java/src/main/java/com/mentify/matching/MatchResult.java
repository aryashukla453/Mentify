package com.mentify.matching;

import java.util.List;

/**
 * Outcome for one mentor.
 *
 * @param percentage 0-100, the sum of the criterion points, rounded
 * @param criteria   points per scored criterion (their max points add up to 100)
 * @param reasons    human-readable explanation of what matched
 * @param notScored  criteria skipped because the mentee did not provide the input
 */
public record MatchResult(
        Long mentorProfileId,
        int percentage,
        List<CriterionScore> criteria,
        List<String> reasons,
        List<String> notScored) {
}
