package com.mentify.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mentify.dto.MentorProfileView;
import com.mentify.dto.MentorSearchCriteria;
import com.mentify.dto.PageResult;
import com.mentify.dto.RecommendationResult;
import com.mentify.dto.MenteeProfileForm;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.exception.ResourceNotFoundException;
import com.mentify.support.TestFixtures;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Mentor search service and recommendation service on real data (H2). */
@SpringBootTest
@ActiveProfiles("test")
class DiscoveryAndRecommendationIntegrationTest {

    @Autowired private MentorProfileService mentorService;
    @Autowired private MenteeProfileService menteeService;
    @Autowired private MentorDiscoveryService discoveryService;
    @Autowired private RecommendationService recommendationService;
    @Autowired private TestFixtures fixtures;

    @AfterEach
    void cleanUp() {
        fixtures.cleanUp();
    }

    private MentorProfileView mentor(String email, String name, int years, String category, boolean accepting,
                                     boolean enabled, String... skills) {
        User u = fixtures.user(email, name, RoleName.ROLE_MENTOR, enabled);
        return mentorService.saveOwn(u.getId(), fixtures.mentorForm("ACME", years, category, accepting, skills));
    }

    // ---------- discovery ----------

    @Test
    void searchPagesThroughMoreThanNineMentors() {
        for (int i = 1; i <= 11; i++) {
            mentor("p" + i + "@example.com", String.format("Mentor %02d", i), i, "Software Development", true, true, "Java");
        }
        MentorSearchCriteria c = new MentorSearchCriteria();
        c.setSort("name");
        PageResult<MentorProfileView> first = discoveryService.search(c);
        assertThat(first.getTotalElements()).isEqualTo(11);
        assertThat(first.getTotalPages()).isEqualTo(2);
        assertThat(first.getContent()).hasSize(9);
        assertThat(first.getContent().get(0).getFullName()).isEqualTo("Mentor 01");
        assertThat(first.isHasNext()).isTrue();

        c.setPage(1);
        PageResult<MentorProfileView> second = discoveryService.search(c);
        assertThat(second.getContent()).extracting(MentorProfileView::getFullName).containsExactly("Mentor 10", "Mentor 11");
        assertThat(second.isHasNext()).isFalse();
    }

    @Test
    void searchFiltersByNameExpertiseSkillsExperienceAndAvailability() {
        mentor("a@example.com", "Asha Verma", 10, "Software Development", true, true, "Java", "Docker");
        mentor("b@example.com", "Ravi Kumar", 3, "Data Science and AI", true, true, "Python");
        mentor("c@example.com", "Busy Bee", 8, "Software Development", false, true, "Java");
        mentor("d@example.com", "Gone Gary", 9, "Software Development", true, false, "Java");

        MentorSearchCriteria byName = new MentorSearchCriteria();
        byName.setQ("asha");
        assertThat(discoveryService.search(byName).getContent()).extracting(MentorProfileView::getFullName)
                .containsExactly("Asha Verma");

        MentorSearchCriteria byField = new MentorSearchCriteria();
        byField.setCategoryId(fixtures.categoryId("Data Science and AI"));
        assertThat(discoveryService.search(byField).getContent()).extracting(MentorProfileView::getFullName)
                .containsExactly("Ravi Kumar");

        MentorSearchCriteria bySkill = new MentorSearchCriteria();
        bySkill.setSkillIds(List.of(fixtures.skillId("Docker")));
        assertThat(discoveryService.search(bySkill).getContent()).extracting(MentorProfileView::getFullName)
                .containsExactly("Asha Verma");

        MentorSearchCriteria byYears = new MentorSearchCriteria();
        byYears.setMinYears(5);
        assertThat(discoveryService.search(byYears).getContent()).extracting(MentorProfileView::getFullName)
                .containsExactly("Asha Verma"); // Busy Bee is not accepting, Gary is disabled

        MentorSearchCriteria everyone = new MentorSearchCriteria();
        everyone.setAvailability("all");
        everyone.setMinYears(5);
        assertThat(discoveryService.search(everyone).getContent()).extracting(MentorProfileView::getFullName)
                .containsExactlyInAnyOrder("Asha Verma", "Busy Bee");
    }

    @Test
    void searchSortsByExperienceByDefaultAndByName() {
        mentor("a@example.com", "Zed Zane", 12, "Software Development", true, true, "Java");
        mentor("b@example.com", "Amy Ames", 2, "Software Development", true, true, "Java");
        assertThat(discoveryService.search(new MentorSearchCriteria()).getContent())
                .extracting(MentorProfileView::getFullName).containsExactly("Zed Zane", "Amy Ames");
        MentorSearchCriteria byName = new MentorSearchCriteria();
        byName.setSort("name");
        assertThat(discoveryService.search(byName).getContent())
                .extracting(MentorProfileView::getFullName).containsExactly("Amy Ames", "Zed Zane");
    }

    @Test
    void mentorDetailsAreVisibleButMissingOrDisabledMentorsAre404() {
        MentorProfileView ok = mentor("a@example.com", "Asha Verma", 10, "Software Development", true, true, "Java");
        MentorProfileView disabled = mentor("d@example.com", "Gone Gary", 9, "Software Development", true, false, "Java");
        assertThat(discoveryService.getMentor(ok.getId()).getFullName()).isEqualTo("Asha Verma");
        assertThatThrownBy(() -> discoveryService.getMentor(disabled.getId())).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> discoveryService.getMentor(987_654L)).isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- recommendations ----------

    @Test
    void recommendationsAreRankedExplainedAndSkipUnavailableMentors() {
        mentor("m1@example.com", "Best Match", 6, "Software Development", true, true, "Java", "Git", "Docker");
        mentor("m2@example.com", "Other Field", 10, "Data Science and AI", true, true, "Python");
        mentor("m3@example.com", "Busy Perfect", 9, "Software Development", false, true, "Java", "Git", "Docker");
        mentor("m4@example.com", "Gone Perfect", 9, "Software Development", true, false, "Java", "Git", "Docker");

        User mentee = fixtures.user("s@example.com", "Sam Student", RoleName.ROLE_MENTEE, true);
        menteeService.saveOwn(mentee.getId(), fixtures.menteeForm("Software Development",
                List.of("Java", "Git"), List.of("Docker")));

        RecommendationResult result = recommendationService.recommendFor(mentee.getId(), 10);
        assertThat(result.isProfileExists()).isTrue();
        assertThat(result.isReadyForMatching()).isTrue();
        assertThat(result.getItems()).extracting(r -> r.getMentor().getFullName())
                .containsExactly("Best Match", "Other Field");
        assertThat(result.getItems().get(0).getPercentage()).isGreaterThan(result.getItems().get(1).getPercentage());
        assertThat(result.getItems().get(0).getReasons()).anyMatch(s -> s.contains("Shares 2 of your 2 skills"));
        assertThat(result.getItems().get(0).getBreakdown()).isNotEmpty();
        // department not given -> expertise is still scored by field; nothing but department-less parts are skipped
        assertThat(recommendationService.recommendFor(mentee.getId(), 1).getItems()).hasSize(1);
    }

    @Test
    void menteeWithoutProfileOrWithoutMatchingInputsGetsGuidanceInsteadOfResults() {
        mentor("m1@example.com", "Best Match", 6, "Software Development", true, true, "Java");
        User noProfile = fixtures.user("s1@example.com", RoleName.ROLE_MENTEE);
        RecommendationResult none = recommendationService.recommendFor(noProfile.getId(), 5);
        assertThat(none.isProfileExists()).isFalse();
        assertThat(none.getItems()).isEmpty();

        User emptyProfile = fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        menteeService.saveOwn(emptyProfile.getId(), new MenteeProfileForm());
        RecommendationResult empty = recommendationService.recommendFor(emptyProfile.getId(), 5);
        assertThat(empty.isProfileExists()).isTrue();
        assertThat(empty.isReadyForMatching()).isFalse();
        assertThat(empty.getItems()).isEmpty();
    }

    @Test
    void missingInputsAreReportedAsNotScored() {
        mentor("m1@example.com", "Best Match", 6, "Software Development", true, true, "Java");
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        menteeService.saveOwn(mentee.getId(), fixtures.menteeForm(null, List.of("Java"), List.of()));
        RecommendationResult result = recommendationService.recommendFor(mentee.getId(), 5);
        assertThat(result.getNotScored()).hasSize(2);
        assertThat(result.getItems().get(0).getPercentage()).isEqualTo(100);
    }
}
