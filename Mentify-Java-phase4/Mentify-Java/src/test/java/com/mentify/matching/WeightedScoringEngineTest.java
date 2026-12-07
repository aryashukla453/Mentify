package com.mentify.matching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mentify.entity.enums.EducationLevel;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Pure unit tests of the rule-based matching algorithm (no Spring, no database). */
class WeightedScoringEngineTest {

    private final WeightedScoringEngine engine = new WeightedScoringEngine(new Weights(35, 30, 20, 15));

    private static MenteeInput mentee(Set<String> skills, Set<String> interests, Long cat, Long dept) {
        return new MenteeInput(skills, interests, cat, dept, EducationLevel.UNDERGRADUATE);
    }

    private static MentorInput mentor(long id, Set<String> skills, Long cat, Long dept, int years) {
        return new MentorInput(id, skills, cat, "Software Development", dept, "CSE", years);
    }

    private MatchResult single(MenteeInput mentee, MentorInput mentor) {
        return engine.rank(mentee, List.of(mentor)).get(0);
    }

    @Test
    void perfectMatchScores100AndIsCaseInsensitive() {
        MenteeInput mentee = mentee(Set.of("Java", "Git"), Set.of("Docker"), 1L, 2L);
        MatchResult r = single(mentee, mentor(1, Set.of("java", "GIT", "docker"), 1L, 2L, 3));
        assertThat(r.percentage()).isEqualTo(100);
        assertThat(r.notScored()).isEmpty();
        assertThat(r.criteria()).hasSize(4);
        assertThat(r.criteria().stream().mapToDouble(CriterionScore::maxPoints).sum()).isEqualTo(100.0, org.assertj.core.data.Offset.offset(0.2));
    }

    @Test
    void noOverlapLeavesOnlyExperiencePoints() {
        MenteeInput mentee = mentee(Set.of("Java"), Set.of("Docker"), 1L, 2L);
        MatchResult r = single(mentee, mentor(1, Set.of("Python"), 9L, 9L, 3));
        // all four criteria apply; experience weight is 15 of 100 and fully satisfied (3 of 3 suggested years)
        assertThat(r.percentage()).isEqualTo(15);
    }

    @Test
    void zeroExperienceAndNoOverlapScoresZero() {
        MenteeInput mentee = mentee(Set.of("Java"), Set.of("Docker"), 1L, 2L);
        assertThat(single(mentee, mentor(1, Set.of("Python"), 9L, 9L, 0)).percentage()).isZero();
    }

    @Test
    void missingInputsAreExcludedAndWeightsRenormalisedTo100() {
        // only skills are given: skills (35) + experience (15) are scored, so they are scaled to 70 + 30
        MenteeInput mentee = mentee(Set.of("Java"), Set.of(), null, null);
        MatchResult r = single(mentee, mentor(1, Set.of("Java"), 1L, 2L, 3));
        assertThat(r.percentage()).isEqualTo(100);
        assertThat(r.criteria()).extracting(CriterionScore::label)
                .containsExactly(WeightedScoringEngine.SKILLS, WeightedScoringEngine.EXPERIENCE);
        assertThat(r.criteria().get(0).maxPoints()).isEqualTo(70.0);
        assertThat(r.criteria().get(1).maxPoints()).isEqualTo(30.0);
        assertThat(r.notScored()).hasSize(2); // interests and expertise
    }

    @Test
    void partialSkillOverlapGivesProportionalScore() {
        MenteeInput mentee = mentee(Set.of("Java", "Python", "Go"), Set.of(), null, null);
        MatchResult r = single(mentee, mentor(1, Set.of("Java"), null, null, 3));
        // skills 1/3 of 70 = 23.33 + experience 30 = 53.33
        assertThat(r.percentage()).isEqualTo(53);
        assertThat(r.reasons()).anyMatch(s -> s.contains("Shares 1 of your 3 skills: Java"));
    }

    @Test
    void experienceIsCappedAtFullScore() {
        MenteeInput mentee = mentee(Set.of("Java"), Set.of(), null, null);
        MatchResult veteran = single(mentee, mentor(1, Set.of("Java"), null, null, 40));
        assertThat(veteran.percentage()).isEqualTo(100);
    }

    @Test
    void experienceRelevanceDependsOnEducationStage() {
        MentorInput m = mentor(1, Set.of("Java"), null, null, 4);
        MenteeInput undergrad = new MenteeInput(Set.of("Java"), Set.of(), null, null, EducationLevel.UNDERGRADUATE);
        MenteeInput professional = new MenteeInput(Set.of("Java"), Set.of(), null, null, EducationLevel.WORKING_PROFESSIONAL);
        assertThat(single(undergrad, m).percentage()).isGreaterThan(single(professional, m).percentage());
    }

    @Test
    void expertiseUsesFieldAndDepartmentWithWeights2And1() {
        MenteeInput mentee = mentee(Set.of(), Set.of(), 1L, 2L);
        // field matches, department does not: expertise ratio 2/3; with experience satisfied
        MatchResult fieldOnly = single(mentee, mentor(1, Set.of(), 1L, 99L, 3));
        MatchResult both = single(mentee, mentor(2, Set.of(), 1L, 2L, 3));
        MatchResult none = single(mentee, mentor(3, Set.of(), 8L, 99L, 3));
        assertThat(both.percentage()).isEqualTo(100);
        assertThat(none.percentage()).isEqualTo(43); // 15 of (20 + 15) = 42.86
        assertThat(fieldOnly.percentage()).isBetween(none.percentage(), both.percentage());
    }

    @Test
    void mentorsAreRankedBestFirst() {
        MenteeInput mentee = mentee(Set.of("Java", "Git"), Set.of(), null, null);
        List<MatchResult> ranked = engine.rank(mentee, List.of(
                mentor(3, Set.of(), null, null, 0),
                mentor(1, Set.of("Java"), null, null, 3),
                mentor(2, Set.of("Java", "Git"), null, null, 3)));
        assertThat(ranked).extracting(MatchResult::mentorProfileId).containsExactly(2L, 1L, 3L);
        assertThat(ranked).extracting(MatchResult::percentage).containsExactly(100, 65, 0);
    }

    @Test
    void equalScoresAreOrderedByExperienceThenId() {
        MenteeInput mentee = mentee(Set.of("Java"), Set.of(), null, null);
        List<MatchResult> ranked = engine.rank(mentee, List.of(
                mentor(5, Set.of("Java"), null, null, 10),
                mentor(2, Set.of("Java"), null, null, 10),
                mentor(9, Set.of("Java"), null, null, 20)));
        assertThat(ranked).extracting(MatchResult::mentorProfileId).containsExactly(9L, 2L, 5L);
    }

    @Test
    void breakdownPointsAddUpToThePercentage() {
        MenteeInput mentee = mentee(Set.of("Java", "Git"), Set.of("Docker", "AWS"), 1L, 2L);
        MatchResult r = single(mentee, mentor(1, Set.of("Java", "Docker"), 1L, 99L, 2));
        double sum = r.criteria().stream().mapToDouble(CriterionScore::points).sum();
        assertThat((double) r.percentage()).isEqualTo(sum, org.assertj.core.data.Offset.offset(0.5));
    }

    @Test
    void customWeightsChangeTheOutcome() {
        WeightedScoringEngine skillsOnly = new WeightedScoringEngine(new Weights(100, 0, 0, 0));
        MenteeInput mentee = mentee(Set.of("Java", "Git"), Set.of(), null, null);
        MatchResult r = skillsOnly.rank(mentee, List.of(mentor(1, Set.of("Java"), null, null, 0))).get(0);
        assertThat(r.percentage()).isEqualTo(50);
    }

    @Test
    void invalidWeightsAreRejected() {
        assertThatThrownBy(() -> new Weights(-1, 10, 10, 10)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new Weights(0, 0, 0, 0)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void menteeInputReportsWhetherMatchingIsPossible() {
        assertThat(mentee(Set.of(), Set.of(), null, null).hasMatchingInputs()).isFalse();
        assertThat(mentee(Set.of("Java"), Set.of(), null, null).hasMatchingInputs()).isTrue();
        assertThat(mentee(Set.of(), Set.of(), 1L, null).hasMatchingInputs()).isTrue();
    }
}
