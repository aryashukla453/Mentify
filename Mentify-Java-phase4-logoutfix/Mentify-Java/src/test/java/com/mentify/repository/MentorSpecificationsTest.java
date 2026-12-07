package com.mentify.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.mentify.dto.MentorSearchCriteria;
import com.mentify.entity.Category;
import com.mentify.entity.MentorProfile;
import com.mentify.entity.Role;
import com.mentify.entity.Skill;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

/** Repository-level test of the dynamic mentor search (runs on H2, each test rolled back). */
@DataJpaTest
@ActiveProfiles("test")
class MentorSpecificationsTest {

    @Autowired private TestEntityManager em;
    @Autowired private MentorProfileRepository repository;

    private Category software;
    private Category data;
    private Skill java;
    private Skill python;

    @BeforeEach
    void seed() {
        Role role = em.persist(new Role(RoleName.ROLE_MENTOR));
        software = em.persist(new Category("Software Development"));
        data = em.persist(new Category("Data Science and AI"));
        java = em.persist(new Skill("Java"));
        python = em.persist(new Skill("Python"));
        mentor(role, "asha@x.com", "Asha Verma", 10, software, true, true, java);
        mentor(role, "ravi@x.com", "Ravi Kumar", 3, software, true, true, java, python);
        mentor(role, "mira@x.com", "Mira Shah", 6, data, true, true, python);
        mentor(role, "busy@x.com", "Busy Bee", 8, software, false, true, java);
        mentor(role, "off@x.com", "Disabled Dan", 9, software, true, false, java);
        mentor(role, "pct@x.com", "Fifty% Off", 1, data, true, true);
        em.flush();
        em.clear();
    }

    private void mentor(Role role, String email, String name, int years, Category cat, boolean accepting,
                        boolean enabled, Skill... skills) {
        User u = new User(email, "$2a$10$hashhashhashhashhashhashhashhashhashhashhashhashhash", name, role);
        u.setEnabled(enabled);
        em.persist(u);
        MentorProfile p = new MentorProfile(u, "Engineer", "ACME", years);
        p.setCategory(cat);
        p.setAcceptingRequests(accepting);
        p.getSkills().addAll(List.of(skills));
        em.persist(p);
    }

    private Page<MentorProfile> search(MentorSearchCriteria c) {
        return repository.findAll(MentorSpecifications.matching(c), PageRequest.of(0, 9, Sort.by("user.fullName")));
    }

    private static List<String> names(Page<MentorProfile> page) {
        return page.getContent().stream().map(p -> p.getUser().getFullName()).toList();
    }

    @Test
    void defaultSearchReturnsOnlyAvailableEnabledMentorsSortedByName() {
        assertThat(names(search(new MentorSearchCriteria())))
                .containsExactly("Asha Verma", "Fifty% Off", "Mira Shah", "Ravi Kumar");
    }

    @Test
    void availabilityAllIncludesMentorsNotAcceptingButNeverDisabledAccounts() {
        MentorSearchCriteria c = new MentorSearchCriteria();
        c.setAvailability("all");
        assertThat(names(search(c))).contains("Busy Bee").doesNotContain("Disabled Dan");
    }

    @Test
    void nameSearchIsCaseInsensitiveAndPartial() {
        MentorSearchCriteria c = new MentorSearchCriteria();
        c.setQ("  rAv ");
        assertThat(names(search(c))).containsExactly("Ravi Kumar");
    }

    @Test
    void percentSignInSearchTextIsLiteral() {
        MentorSearchCriteria c = new MentorSearchCriteria();
        c.setQ("%");
        assertThat(names(search(c))).containsExactly("Fifty% Off");
    }

    @Test
    void filtersByExpertiseCategory() {
        MentorSearchCriteria c = new MentorSearchCriteria();
        c.setCategoryId(data.getId());
        assertThat(names(search(c))).containsExactly("Fifty% Off", "Mira Shah");
    }

    @Test
    void filtersBySkillsMatchingAnySelectedSkillWithoutDuplicates() {
        MentorSearchCriteria c = new MentorSearchCriteria();
        c.setSkillIds(List.of(java.getId(), python.getId()));
        Page<MentorProfile> page = search(c);
        // Ravi has both skills but must appear once
        assertThat(names(page)).containsExactly("Asha Verma", "Mira Shah", "Ravi Kumar");
        assertThat(page.getTotalElements()).isEqualTo(3);
    }

    @Test
    void filtersByMinimumYears() {
        MentorSearchCriteria c = new MentorSearchCriteria();
        c.setMinYears(6);
        assertThat(names(search(c))).containsExactly("Asha Verma", "Mira Shah");
    }

    @Test
    void combinedFiltersNarrowTheResult() {
        MentorSearchCriteria c = new MentorSearchCriteria();
        c.setCategoryId(software.getId());
        c.setSkillIds(List.of(python.getId()));
        assertThat(names(search(c))).containsExactly("Ravi Kumar");
    }

    @Test
    void pagingReportsTotalsAndSplitsPages() {
        MentorSearchCriteria c = new MentorSearchCriteria();
        Page<MentorProfile> first = repository.findAll(MentorSpecifications.matching(c),
                PageRequest.of(0, 2, Sort.by("user.fullName")));
        assertThat(first.getTotalElements()).isEqualTo(4);
        assertThat(first.getTotalPages()).isEqualTo(2);
        assertThat(first.getContent()).hasSize(2);
    }

    @Test
    void candidatesForRecommendationsExcludeBusyAndDisabledMentors() {
        List<String> names = repository.findByAcceptingRequestsTrueAndUserEnabledTrue().stream()
                .map(p -> p.getUser().getFullName()).toList();
        assertThat(names).containsExactlyInAnyOrder("Asha Verma", "Ravi Kumar", "Mira Shah", "Fifty% Off");
    }
}
