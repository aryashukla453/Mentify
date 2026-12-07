package com.mentify.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mentify.dto.MenteeProfileForm;
import com.mentify.dto.MenteeProfileView;
import com.mentify.dto.MentorProfileForm;
import com.mentify.dto.MentorProfileView;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.exception.BadRequestException;
import com.mentify.exception.ForbiddenOperationException;
import com.mentify.repository.MenteeProfileRepository;
import com.mentify.repository.MentorProfileRepository;
import com.mentify.support.TestFixtures;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Profile services against the real application context and H2 (no open-in-view: views must be fully loaded). */
@SpringBootTest
@ActiveProfiles("test")
class ProfileServicesIntegrationTest {

    @Autowired private MentorProfileService mentorService;
    @Autowired private MenteeProfileService menteeService;
    @Autowired private MentorProfileRepository mentorRepository;
    @Autowired private MenteeProfileRepository menteeRepository;
    @Autowired private TestFixtures fixtures;

    @AfterEach
    void cleanUp() {
        fixtures.cleanUp();
    }

    // ---------- mentor ----------

    @Test
    void mentorProfileIsCreatedAndReadBack() {
        User mentor = fixtures.user("m1@example.com", RoleName.ROLE_MENTOR);
        assertThat(mentorService.findOwn(mentor.getId())).isEmpty();

        MentorProfileForm form = fixtures.mentorForm("Acme", 7, "Software Development", true, "Java", "Git");
        form.setBio("  Backend engineer  ");
        form.setQualification("B.Tech CSE");
        form.setDepartmentId(fixtures.departmentId("Computer Science and Engineering"));
        MentorProfileView view = mentorService.saveOwn(mentor.getId(), form);

        assertThat(view.getId()).isNotNull();
        assertThat(view.getFullName()).isEqualTo("Test m1@example.com");
        assertThat(view.getCompany()).isEqualTo("Acme");
        assertThat(view.getBio()).isEqualTo("Backend engineer");
        assertThat(view.getYearsExperience()).isEqualTo(7);
        assertThat(view.getCategoryName()).isEqualTo("Software Development");
        assertThat(view.getDepartmentName()).isEqualTo("Computer Science and Engineering");
        assertThat(view.getSkills()).containsExactly("Git", "Java");
        assertThat(view.isAcceptingRequests()).isTrue();
        assertThat(view.getCompleteness()).isEqualTo(100);
        assertThat(mentorService.findOwn(mentor.getId())).isPresent();
    }

    @Test
    void updatingKeepsOneProfileAndReplacesValues() {
        User mentor = fixtures.user("m2@example.com", RoleName.ROLE_MENTOR);
        mentorService.saveOwn(mentor.getId(), fixtures.mentorForm("Acme", 7, "Software Development", true, "Java", "Git"));

        MentorProfileForm update = fixtures.mentorForm("Globex", 9, "Cloud and DevOps", false, "Docker");
        MentorProfileView view = mentorService.saveOwn(mentor.getId(), update);

        assertThat(mentorRepository.count()).isEqualTo(1);
        assertThat(view.getCompany()).isEqualTo("Globex");
        assertThat(view.getYearsExperience()).isEqualTo(9);
        assertThat(view.getCategoryName()).isEqualTo("Cloud and DevOps");
        assertThat(view.getSkills()).containsExactly("Docker");
        assertThat(view.isAcceptingRequests()).isFalse();
    }

    @Test
    void formIsPrefilledFromTheSavedProfile() {
        User mentor = fixtures.user("m3@example.com", RoleName.ROLE_MENTOR);
        assertThat(mentorService.formFor(mentor.getId()).getJobTitle()).isNull();
        mentorService.saveOwn(mentor.getId(), fixtures.mentorForm("Acme", 4, "Cyber Security", true, "Networking"));
        MentorProfileForm form = mentorService.formFor(mentor.getId());
        assertThat(form.getCompany()).isEqualTo("Acme");
        assertThat(form.getSkillIds()).containsExactly(fixtures.skillId("Networking"));
    }

    @Test
    void blankOptionalFieldsAreStoredAsNull() {
        User mentor = fixtures.user("m4@example.com", RoleName.ROLE_MENTOR);
        MentorProfileForm form = fixtures.mentorForm("Acme", 1, "Software Development", true, "Java");
        form.setBio("   ");
        form.setQualification("");
        MentorProfileView view = mentorService.saveOwn(mentor.getId(), form);
        assertThat(view.getBio()).isNull();
        assertThat(view.getQualification()).isNull();
    }

    @Test
    void unknownSkillOrCategoryIsRejectedAndNothingIsSaved() {
        User mentor = fixtures.user("m5@example.com", RoleName.ROLE_MENTOR);
        MentorProfileForm badSkill = fixtures.mentorForm("Acme", 1, "Software Development", true, "Java");
        badSkill.setSkillIds(List.of(999_999L));
        assertThatThrownBy(() -> mentorService.saveOwn(mentor.getId(), badSkill)).isInstanceOf(BadRequestException.class);

        MentorProfileForm badCategory = fixtures.mentorForm("Acme", 1, "Software Development", true, "Java");
        badCategory.setCategoryId(999_999L);
        assertThatThrownBy(() -> mentorService.saveOwn(mentor.getId(), badCategory)).isInstanceOf(BadRequestException.class);

        assertThat(mentorRepository.count()).isZero();
    }

    // ---------- mentee ----------

    @Test
    void menteeProfileIsCreatedUpdatedAndReadBack() {
        User mentee = fixtures.user("s1@example.com", RoleName.ROLE_MENTEE);
        assertThat(menteeService.findOwn(mentee.getId())).isEmpty();

        MenteeProfileForm form = fixtures.menteeForm("Data Science and AI", List.of("Python"), List.of("Machine Learning", "SQL"));
        form.setInstitution("Acropolis Institute");
        form.setYearOfStudy(3);
        form.setMentorshipNeeds("Help with a first ML project");
        form.setDepartmentId(fixtures.departmentId("Computer Science and Engineering"));
        MenteeProfileView view = menteeService.saveOwn(mentee.getId(), form);

        assertThat(view.getTargetCategoryName()).isEqualTo("Data Science and AI");
        assertThat(view.getSkills()).containsExactly("Python");
        assertThat(view.getInterests()).containsExactly("Machine Learning", "SQL");
        assertThat(view.getInstitution()).isEqualTo("Acropolis Institute");
        assertThat(view.getYearOfStudy()).isEqualTo(3);
        assertThat(view.getCompleteness()).isEqualTo(100);

        MenteeProfileForm update = fixtures.menteeForm(null, List.of(), List.of("Java"));
        update.setCareerGoals("Cloud engineer");
        MenteeProfileView updated = menteeService.saveOwn(mentee.getId(), update);

        assertThat(menteeRepository.count()).isEqualTo(1);
        assertThat(updated.getTargetCategoryName()).isNull();
        assertThat(updated.getSkills()).isEmpty();
        assertThat(updated.getInterests()).containsExactly("Java");
        assertThat(updated.getCareerGoals()).isEqualTo("Cloud engineer");
    }

    // ---------- ownership and role rules ----------

    @Test
    void eachMentorOnlyAffectsOwnProfile() {
        User a = fixtures.user("a@example.com", RoleName.ROLE_MENTOR);
        User b = fixtures.user("b@example.com", RoleName.ROLE_MENTOR);
        mentorService.saveOwn(a.getId(), fixtures.mentorForm("CompanyA", 5, "Software Development", true, "Java"));
        assertThat(mentorService.findOwn(b.getId())).isEmpty();

        mentorService.saveOwn(b.getId(), fixtures.mentorForm("CompanyB", 8, "Cyber Security", true, "Networking"));
        mentorService.saveOwn(a.getId(), fixtures.mentorForm("CompanyA2", 6, "Software Development", true, "Java"));

        assertThat(mentorService.findOwn(a.getId()).orElseThrow().getCompany()).isEqualTo("CompanyA2");
        assertThat(mentorService.findOwn(b.getId()).orElseThrow().getCompany()).isEqualTo("CompanyB");
        assertThat(mentorRepository.count()).isEqualTo(2);
    }

    @Test
    void roleMismatchIsForbidden() {
        User mentee = fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        User mentor = fixtures.user("m6@example.com", RoleName.ROLE_MENTOR);
        User admin = fixtures.user("adm@example.com", RoleName.ROLE_ADMIN);

        assertThatThrownBy(() -> mentorService.saveOwn(mentee.getId(),
                fixtures.mentorForm("Acme", 1, "Software Development", true, "Java")))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> menteeService.saveOwn(mentor.getId(), new MenteeProfileForm()))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> mentorService.saveOwn(admin.getId(),
                fixtures.mentorForm("Acme", 1, "Software Development", true, "Java")))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThat(mentorRepository.count()).isZero();
        assertThat(menteeRepository.count()).isZero();
    }
}
