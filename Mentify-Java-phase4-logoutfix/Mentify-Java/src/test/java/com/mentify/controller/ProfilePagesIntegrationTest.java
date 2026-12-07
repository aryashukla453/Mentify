package com.mentify.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.mentify.entity.MentorProfile;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.repository.MenteeProfileRepository;
import com.mentify.repository.MentorProfileRepository;
import com.mentify.service.MentorProfileService;
import com.mentify.support.TestFixtures;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * JSP page controllers through the real security chain: access control by role, ownership, validation,
 * create/update flow, discovery and recommendations. (JSP bodies are not rendered by MockMvc; view names and models are checked.)
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfilePagesIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TestFixtures fixtures;
    @Autowired private MentorProfileRepository mentorProfileRepository;
    @Autowired private MenteeProfileRepository menteeProfileRepository;
    @Autowired private MentorProfileService mentorProfileService;

    @AfterEach
    void cleanUp() {
        fixtures.cleanUp();
    }

    private MockHttpServletRequestBuilder mentorProfilePost(Cookie cookie) {
        return post("/mentor/profile/edit").with(csrf()).cookie(cookie)
                .param("jobTitle", "Staff Engineer").param("company", "Acme")
                .param("bio", "Builds backend systems").param("qualification", "B.Tech")
                .param("yearsExperience", "8")
                .param("categoryId", String.valueOf(fixtures.categoryId("Software Development")))
                .param("departmentId", String.valueOf(fixtures.departmentId("Computer Science and Engineering")))
                .param("skillIds", String.valueOf(fixtures.skillId("Java")), String.valueOf(fixtures.skillId("Git")))
                .param("preferredCommunication", "VIDEO")
                .param("_acceptingRequests", "on").param("acceptingRequests", "true");
    }

    // ---------- access control ----------

    @Test
    void anonymousUsersAreSentToLogin() throws Exception {
        mockMvc.perform(get("/mentor/profile")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/mentee/profile")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/mentee/mentors")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
    }

    @Test
    void menteeCannotUseMentorProfilePages() throws Exception {
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Cookie cookie = TestFixtures.login(mockMvc, "s@example.com");
        mockMvc.perform(get("/mentor/profile").cookie(cookie)).andExpect(status().isForbidden());
        mockMvc.perform(get("/mentor/profile/edit").cookie(cookie)).andExpect(status().isForbidden());
        mockMvc.perform(mentorProfilePost(cookie)).andExpect(status().isForbidden());
        assertThat(mentorProfileRepository.count()).isZero();
    }

    @Test
    void mentorCannotUseMenteePagesOrDiscovery() throws Exception {
        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");
        mockMvc.perform(get("/mentee/profile").cookie(cookie)).andExpect(status().isForbidden());
        mockMvc.perform(get("/mentee/mentors").cookie(cookie)).andExpect(status().isForbidden());
        mockMvc.perform(get("/mentee/recommendations").cookie(cookie)).andExpect(status().isForbidden());
        mockMvc.perform(post("/mentee/profile/edit").with(csrf()).cookie(cookie)).andExpect(status().isForbidden());
        assertThat(menteeProfileRepository.count()).isZero();
    }

    @Test
    void profilePostWithoutCsrfTokenIsRejected() throws Exception {
        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");
        mockMvc.perform(post("/mentor/profile/edit").cookie(cookie).param("jobTitle", "X")).andExpect(status().isForbidden());
        assertThat(mentorProfileRepository.count()).isZero();
    }

    // ---------- mentor create / view / edit ----------

    @Test
    void mentorWithoutProfileIsGuidedToTheEditForm() throws Exception {
        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");
        mockMvc.perform(get("/mentor/profile").cookie(cookie))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentor/profile/edit"));
        mockMvc.perform(get("/mentor/profile/edit").cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("mentor/profile-edit"))
                .andExpect(model().attributeExists("form", "categories", "departments", "allSkills"))
                .andExpect(model().attribute("isNew", true));
    }

    @Test
    void mentorCreatesThenViewsAndEditsOwnProfile() throws Exception {
        User mentor = fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");

        mockMvc.perform(mentorProfilePost(cookie))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentor/profile"));
        MentorProfile saved = mentorProfileRepository.findByUserId(mentor.getId()).orElseThrow();
        assertThat(saved.getYearsExperience()).isEqualTo(8);

        mockMvc.perform(get("/mentor/profile").cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("mentor/profile"))
                .andExpect(model().attribute("profile", hasProperty("company", is("Acme"))));

        // edit: change the company through the same endpoint
        mockMvc.perform(post("/mentor/profile/edit").with(csrf()).cookie(cookie)
                        .param("jobTitle", "Principal Engineer").param("company", "Globex").param("yearsExperience", "9")
                        .param("categoryId", String.valueOf(fixtures.categoryId("Cloud and DevOps")))
                        .param("skillIds", String.valueOf(fixtures.skillId("Docker")))
                        .param("preferredCommunication", "ANY").param("_acceptingRequests", "on"))
                .andExpect(status().is3xxRedirection());
        assertThat(mentorProfileRepository.count()).isEqualTo(1);
        mockMvc.perform(get("/mentor/profile").cookie(cookie))
                .andExpect(model().attribute("profile", hasProperty("company", is("Globex"))))
                // unchecked checkbox (only the hidden marker is sent) switches availability off
                .andExpect(model().attribute("profile", hasProperty("acceptingRequests", is(false))));
    }

    @Test
    void invalidMentorFormIsShownAgainWithFieldErrorsAndNothingIsSaved() throws Exception {
        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");
        mockMvc.perform(post("/mentor/profile/edit").with(csrf()).cookie(cookie)
                        .param("jobTitle", "  ").param("company", "Acme").param("yearsExperience", "-3")
                        .param("preferredCommunication", "ANY"))
                .andExpect(status().isOk())
                .andExpect(view().name("mentor/profile-edit"))
                .andExpect(model().attribute("errors", hasKey("jobTitle")))
                .andExpect(model().attribute("errors", hasKey("yearsExperience")))
                .andExpect(model().attribute("errors", hasKey("categoryId")))
                .andExpect(model().attribute("errors", hasKey("skillIds")));
        assertThat(mentorProfileRepository.count()).isZero();
    }

    @Test
    void nonNumericYearsAndUnknownSkillAreReportedNotCrashed() throws Exception {
        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");
        mockMvc.perform(post("/mentor/profile/edit").with(csrf()).cookie(cookie)
                        .param("jobTitle", "Eng").param("company", "Acme").param("yearsExperience", "abc")
                        .param("categoryId", String.valueOf(fixtures.categoryId("Software Development")))
                        .param("skillIds", String.valueOf(fixtures.skillId("Java"))))
                .andExpect(status().isOk()).andExpect(model().attribute("errors", hasKey("yearsExperience")));
        mockMvc.perform(post("/mentor/profile/edit").with(csrf()).cookie(cookie)
                        .param("jobTitle", "Eng").param("company", "Acme").param("yearsExperience", "4")
                        .param("categoryId", String.valueOf(fixtures.categoryId("Software Development")))
                        .param("skillIds", "999999"))
                .andExpect(status().isOk()).andExpect(model().attribute("errors", hasKey("form")));
        assertThat(mentorProfileRepository.count()).isZero();
    }

    @Test
    void forgedIdParametersCannotTouchAnotherMentorsProfile() throws Exception {
        User victim = fixtures.user("victim@example.com", RoleName.ROLE_MENTOR);
        mentorProfileService.saveOwn(victim.getId(), fixtures.mentorForm("VictimCo", 5, "Cyber Security", true, "Networking"));
        Long victimProfileId = mentorProfileRepository.findByUserId(victim.getId()).orElseThrow().getId();

        User attacker = fixtures.user("attacker@example.com", RoleName.ROLE_MENTOR);
        Cookie cookie = TestFixtures.login(mockMvc, "attacker@example.com");
        mockMvc.perform(mentorProfilePost(cookie)
                        .param("id", String.valueOf(victimProfileId))
                        .param("userId", String.valueOf(victim.getId()))
                        .param("user.id", String.valueOf(victim.getId())))
                .andExpect(status().is3xxRedirection());

        MentorProfile victimProfile = mentorProfileRepository.findByUserId(victim.getId()).orElseThrow();
        assertThat(victimProfile.getId()).isEqualTo(victimProfileId);
        assertThat(victimProfile.getCompany()).isEqualTo("VictimCo");
        assertThat(mentorProfileRepository.findByUserId(attacker.getId()).orElseThrow().getCompany()).isEqualTo("Acme");
        assertThat(mentorProfileRepository.count()).isEqualTo(2);
    }

    // ---------- mentee ----------

    @Test
    void menteeCreatesProfileAndSeesRecommendations() throws Exception {
        User mentor = fixtures.user("m@example.com", "Mia Mentor", RoleName.ROLE_MENTOR, true);
        mentorProfileService.saveOwn(mentor.getId(),
                fixtures.mentorForm("Acme", 6, "Software Development", true, "Java", "Git"));
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Cookie cookie = TestFixtures.login(mockMvc, "s@example.com");

        mockMvc.perform(get("/mentee/profile").cookie(cookie))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentee/profile/edit"));
        mockMvc.perform(get("/mentee/profile/edit").cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("mentee/profile-edit"))
                .andExpect(model().attributeExists("form", "educationLevels", "allSkills"));

        mockMvc.perform(post("/mentee/profile/edit").with(csrf()).cookie(cookie)
                        .param("educationLevel", "UNDERGRADUATE").param("yearOfStudy", "3")
                        .param("careerGoals", "Backend developer")
                        .param("targetCategoryId", String.valueOf(fixtures.categoryId("Software Development")))
                        .param("skillIds", String.valueOf(fixtures.skillId("Java")))
                        .param("interestIds", String.valueOf(fixtures.skillId("Git")))
                        .param("preferredCommunication", "ANY"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentee/profile"));
        assertThat(menteeProfileRepository.count()).isEqualTo(1);

        mockMvc.perform(get("/mentee/profile").cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("mentee/profile"));
        mockMvc.perform(get("/mentee/recommendations").cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("mentee/recommendations"))
                .andExpect(model().attribute("recommendations", hasProperty("readyForMatching", is(true))));
        mockMvc.perform(get("/mentee/dashboard").cookie(cookie))
                .andExpect(status().isOk()).andExpect(model().attributeExists("profile", "recommendations"));
    }

    @Test
    void invalidMenteeFormIsRejected() throws Exception {
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Cookie cookie = TestFixtures.login(mockMvc, "s@example.com");
        mockMvc.perform(post("/mentee/profile/edit").with(csrf()).cookie(cookie)
                        .param("educationLevel", "UNDERGRADUATE").param("yearOfStudy", "99").param("preferredCommunication", "ANY"))
                .andExpect(status().isOk()).andExpect(view().name("mentee/profile-edit"))
                .andExpect(model().attribute("errors", hasKey("yearOfStudy")));
        mockMvc.perform(post("/mentee/profile/edit").with(csrf()).cookie(cookie)
                        .param("educationLevel", "NOT_A_LEVEL").param("preferredCommunication", "ANY"))
                .andExpect(status().isOk()).andExpect(model().attribute("errors", hasKey("educationLevel")));
        assertThat(menteeProfileRepository.count()).isZero();
    }

    // ---------- discovery ----------

    @Test
    void discoveryFiltersAndShowsMentorDetails() throws Exception {
        User asha = fixtures.user("a@example.com", "Asha Verma", RoleName.ROLE_MENTOR, true);
        mentorProfileService.saveOwn(asha.getId(), fixtures.mentorForm("Acme", 10, "Software Development", true, "Java"));
        User ravi = fixtures.user("r@example.com", "Ravi Kumar", RoleName.ROLE_MENTOR, true);
        mentorProfileService.saveOwn(ravi.getId(), fixtures.mentorForm("Globex", 2, "Data Science and AI", true, "Python"));
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Cookie cookie = TestFixtures.login(mockMvc, "s@example.com");

        mockMvc.perform(get("/mentee/mentors").cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("mentee/mentors"))
                .andExpect(model().attribute("result", hasProperty("totalElements", is(2L))));
        mockMvc.perform(get("/mentee/mentors").cookie(cookie).param("q", "ravi"))
                .andExpect(model().attribute("result", hasProperty("totalElements", is(1L))));
        mockMvc.perform(get("/mentee/mentors").cookie(cookie).param("minYears", "5"))
                .andExpect(model().attribute("result", hasProperty("totalElements", is(1L))));
        mockMvc.perform(get("/mentee/mentors").cookie(cookie).param("skillIds", String.valueOf(fixtures.skillId("Python"))))
                .andExpect(model().attribute("result", hasProperty("totalElements", is(1L))));

        Long ashaProfileId = mentorProfileRepository.findByUserId(asha.getId()).orElseThrow().getId();
        mockMvc.perform(get("/mentee/mentors/" + ashaProfileId).cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("mentee/mentor-detail"))
                .andExpect(model().attribute("mentor", hasProperty("fullName", is("Asha Verma"))));
        mockMvc.perform(get("/mentee/mentors/987654").cookie(cookie)).andExpect(status().isNotFound());
    }

    @Test
    void invalidDiscoveryFiltersFallBackToTheDefaultSearch() throws Exception {
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Cookie cookie = TestFixtures.login(mockMvc, "s@example.com");
        mockMvc.perform(get("/mentee/mentors").cookie(cookie).param("minYears", "-5"))
                .andExpect(status().isOk()).andExpect(model().attributeExists("errorMessage", "result"));
        mockMvc.perform(get("/mentee/mentors").cookie(cookie).param("minYears", "abc"))
                .andExpect(status().isOk()).andExpect(model().attributeExists("errorMessage", "result"));
    }
}
