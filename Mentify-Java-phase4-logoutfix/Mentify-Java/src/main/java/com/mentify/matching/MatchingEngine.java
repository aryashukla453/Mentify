package com.mentify.matching;

import java.util.Collection;
import java.util.List;

/**
 * Ranks mentors for a mentee. The current implementation is a transparent rule-based weighted
 * scorer (see WeightedScoringEngine). It is NOT machine learning; the interface exists so a
 * different strategy could be plugged in later without touching controllers or services.
 */
public interface MatchingEngine {

    /** Returns every mentor with a score, best match first. */
    List<MatchResult> rank(MenteeInput mentee, Collection<MentorInput> mentors);
}
