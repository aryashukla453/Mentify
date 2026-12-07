package com.mentify.matching;

import com.mentify.config.MentifyProperties;

/** Relative weights of the four criteria. Only their ratio matters; they are normalised per mentee. */
public record Weights(int skills, int interests, int expertise, int experience) {

    public Weights {
        if (skills < 0 || interests < 0 || expertise < 0 || experience < 0) {
            throw new IllegalStateException("Matching weights must not be negative");
        }
        if (skills + interests + expertise + experience == 0) {
            throw new IllegalStateException("At least one matching weight must be greater than zero");
        }
    }

    public static Weights from(MentifyProperties.Matching m) {
        return new Weights(m.weightSkills(), m.weightInterests(), m.weightExpertise(), m.weightExperience());
    }
}
