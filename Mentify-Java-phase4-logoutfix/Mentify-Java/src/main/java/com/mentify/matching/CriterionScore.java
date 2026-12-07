package com.mentify.matching;

/** Points earned for one criterion. points and maxPoints are on the final 0-100 scale (after re-normalisation). */
public record CriterionScore(String label, double points, double maxPoints) {
}
