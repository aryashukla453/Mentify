package com.mentify.matching;

import com.mentify.config.MentifyProperties;
import com.mentify.entity.enums.EducationLevel;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Rule-based weighted scoring (not AI / machine learning). Four criteria:
 * <ol>
 *   <li><b>Skill similarity</b> - share of the mentee's own skills that the mentor also has (common ground).</li>
 *   <li><b>Interest similarity</b> - share of the topics the mentee wants to learn that the mentor teaches.</li>
 *   <li><b>Expertise compatibility</b> - mentor's field equals the mentee's target field (weight 2) and
 *       mentor's department equals the mentee's department (weight 1).</li>
 *   <li><b>Experience relevance</b> - min(1, mentor years / years suggested for the mentee's education stage).</li>
 * </ol>
 * Each criterion yields a ratio between 0 and 1. If the mentee did not supply the input for a criterion,
 * that criterion is left out and the remaining weights are re-normalised to 100, so a missing input never
 * lowers or invents a score. percentage = sum over scored criteria of 100 * weight * ratio / (sum of scored weights).
 */
@Component
public class WeightedScoringEngine implements MatchingEngine {

    static final String SKILLS = "Skill similarity";
    static final String INTERESTS = "Interest similarity";
    static final String EXPERTISE = "Expertise compatibility";
    static final String EXPERIENCE = "Experience relevance";

    private final Weights weights;

    @Autowired
    public WeightedScoringEngine(MentifyProperties properties) {
        this(Weights.from(properties.matching()));
    }

    public WeightedScoringEngine(Weights weights) {
        this.weights = weights;
    }

    /** Mentor experience (years) that is considered fully sufficient for each education stage. */
    static int yearsSuggestedFor(EducationLevel level) {
        if (level == null) {
            return 5;
        }
        return switch (level) {
            case UNDERGRADUATE -> 3;
            case POSTGRADUATE -> 5;
            case PHD -> 8;
            case WORKING_PROFESSIONAL -> 8;
            case OTHER -> 5;
        };
    }

    @Override
    public List<MatchResult> rank(MenteeInput mentee, Collection<MentorInput> mentors) {
        List<Scored> scored = new ArrayList<>();
        for (MentorInput mentor : mentors) {
            scored.add(score(mentee, mentor));
        }
        return scored.stream()
                .sorted(Comparator.<Scored>comparingInt(s -> s.result().percentage()).reversed()
                        .thenComparing(Comparator.<Scored>comparingDouble(Scored::raw).reversed())
                        .thenComparing(Comparator.<Scored>comparingInt(Scored::years).reversed())
                        .thenComparingLong(s -> s.result().mentorProfileId()))
                .map(Scored::result)
                .toList();
    }

    private record Scored(MatchResult result, double raw, int years) {
    }

    private Scored score(MenteeInput mentee, MentorInput mentor) {
        // criterion label -> {weight, ratio}; LinkedHashMap keeps a stable display order
        Map<String, double[]> parts = new LinkedHashMap<>();
        List<String> reasons = new ArrayList<>();
        List<String> notScored = new ArrayList<>();

        // 1. skills
        if (!mentee.skills().isEmpty()) {
            Set<String> matched = overlap(mentee.skills(), mentor.skills());
            parts.put(SKILLS, new double[] {weights.skills(), (double) matched.size() / mentee.skills().size()});
            if (!matched.isEmpty()) {
                reasons.add("Shares " + matched.size() + " of your " + mentee.skills().size()
                        + " skills: " + String.join(", ", matched));
            }
        } else {
            notScored.add(SKILLS + " (add your skills to your profile)");
        }

        // 2. interests
        if (!mentee.interests().isEmpty()) {
            Set<String> matched = overlap(mentee.interests(), mentor.skills());
            parts.put(INTERESTS, new double[] {weights.interests(), (double) matched.size() / mentee.interests().size()});
            if (!matched.isEmpty()) {
                reasons.add("Can teach " + matched.size() + " of your " + mentee.interests().size()
                        + " topics of interest: " + String.join(", ", matched));
            }
        } else {
            notScored.add(INTERESTS + " (add topics you want to learn)");
        }

        // 3. expertise: field (weight 2) + department (weight 1), only the parts the mentee provided
        double partWeight = 0;
        double partEarned = 0;
        if (mentee.targetCategoryId() != null) {
            partWeight += 2;
            if (mentee.targetCategoryId().equals(mentor.categoryId())) {
                partEarned += 2;
                reasons.add("Works in your target field" + named(mentor.categoryName()));
            }
        }
        if (mentee.departmentId() != null) {
            partWeight += 1;
            if (mentee.departmentId().equals(mentor.departmentId())) {
                partEarned += 1;
                reasons.add("Same department as you" + named(mentor.departmentName()));
            }
        }
        if (partWeight > 0) {
            parts.put(EXPERTISE, new double[] {weights.expertise(), partEarned / partWeight});
        } else {
            notScored.add(EXPERTISE + " (choose your target field or department)");
        }

        // 4. experience (education level always has a value; null falls back to a default stage)
        int suggested = yearsSuggestedFor(mentee.educationLevel());
        double expRatio = Math.min(1.0, (double) mentor.yearsExperience() / suggested);
        parts.put(EXPERIENCE, new double[] {weights.experience(), expRatio});
        reasons.add(mentor.yearsExperience() >= suggested
                ? mentor.yearsExperience() + " years of experience (enough for your stage; " + suggested + " suggested)"
                : mentor.yearsExperience() + " years of experience (" + suggested + " suggested for your stage)");

        double totalWeight = parts.values().stream().mapToDouble(p -> p[0]).sum();
        List<CriterionScore> criteria = new ArrayList<>();
        double raw = 0;
        if (totalWeight > 0) {
            for (Map.Entry<String, double[]> e : parts.entrySet()) {
                double max = 100.0 * e.getValue()[0] / totalWeight;
                double points = max * e.getValue()[1];
                raw += points;
                criteria.add(new CriterionScore(e.getKey(), round1(points), round1(max)));
            }
        }
        int percentage = (int) Math.round(raw);
        return new Scored(new MatchResult(mentor.profileId(), percentage, criteria, reasons, notScored),
                raw, mentor.yearsExperience());
    }

    /** Case-insensitive intersection; returns the mentee's spelling of the matching names, sorted. */
    private static Set<String> overlap(Set<String> wanted, Set<String> available) {
        Set<String> availableLower = new TreeSet<>();
        available.forEach(a -> availableLower.add(a.toLowerCase(Locale.ROOT)));
        Set<String> matched = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String w : wanted) {
            if (availableLower.contains(w.toLowerCase(Locale.ROOT))) {
                matched.add(w);
            }
        }
        return matched;
    }

    private static String named(String name) {
        return name == null || name.isBlank() ? "" : " (" + name + ")";
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
