package com.mentify.dto;

import java.util.List;

/**
 * Recommendations plus the information the page needs to guide the mentee.
 *
 * @param profileExists   the mentee has created a profile
 * @param readyForMatching the profile has at least one matching input (skills, interests, target field or department)
 * @param notScored       criteria that were skipped because their input is missing
 */
public class RecommendationResult {

    private final boolean profileExists;
    private final boolean readyForMatching;
    private final List<RecommendationView> items;
    private final List<String> notScored;

    public RecommendationResult(boolean profileExists, boolean readyForMatching,
                                List<RecommendationView> items, List<String> notScored) {
        this.profileExists = profileExists;
        this.readyForMatching = readyForMatching;
        this.items = items;
        this.notScored = notScored;
    }

    public boolean isProfileExists() { return profileExists; }
    public boolean isReadyForMatching() { return readyForMatching; }
    public List<RecommendationView> getItems() { return items; }
    public List<String> getNotScored() { return notScored; }
}
