package com.mentify.dto;

import java.util.List;

/** One recommended mentor with the transparent explanation of the score. */
public class RecommendationView {

    private final MentorProfileView mentor;
    private final int percentage;
    /** e.g. "Skill similarity: 21.0 / 38.9" */
    private final List<String> breakdown;
    private final List<String> reasons;

    public RecommendationView(MentorProfileView mentor, int percentage, List<String> breakdown, List<String> reasons) {
        this.mentor = mentor;
        this.percentage = percentage;
        this.breakdown = breakdown;
        this.reasons = reasons;
    }

    public MentorProfileView getMentor() { return mentor; }
    public int getPercentage() { return percentage; }
    public List<String> getBreakdown() { return breakdown; }
    public List<String> getReasons() { return reasons; }
}
