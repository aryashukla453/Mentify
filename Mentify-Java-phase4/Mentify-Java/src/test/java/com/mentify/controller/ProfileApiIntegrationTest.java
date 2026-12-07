package com.mentify.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.repository.MentorProfileRepository;
import com.mentify.service.MentorProfileService;
import com.mentify.support.TestFixtures;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** REST endpoints for profiles, mentor search and recommendations: JSON shape, validation and 401/403 behaviour. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TestFixtures fixtures;
    @Autowired private MentorProfileRepository mentorProfileRepository;
    @Autowired private MentorProfileService mentorProfileService;

    @AfterEach
    void cleanUp() {
        fixtures.cleanUp();
    }

    private String mentorJson(String company) {
        return mentorJson(company, fixtures.skillId("Java") + "," + fixtures.skillId("Git"));
    }

    private String mentorJson(String company, String skillIdsCsv) {
        return "{\"jobTitle\":\"Engineer\",\"company\":\"" + company + "\",\"yearsExperience\":5,"
                + "\"categoryId\":" + fixtures.categoryId("Software Development") + ","
                + "\"skillIds\":[" + skillIdsCsv + "],"
                + "\"preferredCommunication\":\"ANY\",\"acceptingRequests\":true}";
    }

    @Test
    void apiRequiresAuthenticationAndTheRightRole() throws Exception {
        mockMvc.perform(get("/api/mentor/profile")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/mentee/mentors")).andExpect(status().isUnauthorized());

        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Cookie mentee = TestFixtures.login(mockMvc, "s@example.com");
        mockMvc.perform(get("/api/mentor/profile").cookie(mentee))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mockMvc.perform(put("/api/mentor/profile").with(csrf()).cookie(mentee)
                        .contentType(MediaType.APPLICATION_JSON).content(mentorJson("Acme")))
                .andExpect(status().isForbidden());

        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie mentor = TestFixtures.login(mockMvc, "m@example.com");
        mockMvc.perform(get("/api/mentee/mentors").cookie(mentor)).andExpect(status().isForbidden());
        assertThat(mentorProfileRepository.count()).isZero();
    }

    @Test
    void mentorProfileCanBeCreatedReadAndUpdatedThroughTheApi() throws Exception {
        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");

        mockMvc.perform(get("/api/mentor/profile").cookie(cookie)).andExpect(status().isNotFound());
        mockMvc.perform(put("/api/mentor/profile").with(csrf()).cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON).content(mentorJson("Acme")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.company").value("Acme"))
                .andExpect(jsonPath("$.categoryName").value("Software Development"))
                .andExpect(jsonPath("$.skills[0]").value("Git"))
                .andExpect(jsonPath("$.email").doesNotExist());
        mockMvc.perform(put("/api/mentor/profile").with(csrf()).cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON).content(mentorJson("Globex")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/mentor/profile").cookie(cookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.company").value("Globex"));
        assertThat(mentorProfileRepository.count()).isEqualTo(1);
    }

    @Test
    void invalidMentorPayloadsReturn400() throws Exception {
        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");
        mockMvc.perform(put("/api/mentor/profile").with(csrf()).cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"jobTitle\":\"\",\"yearsExperience\":99}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.jobTitle").exists())
                .andExpect(jsonPath("$.fieldErrors.company").exists())
                .andExpect(jsonPath("$.fieldErrors.yearsExperience").exists())
                .andExpect(jsonPath("$.fieldErrors.skillIds").exists());
        mockMvc.perform(put("/api/mentor/profile").with(csrf()).cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mentorJson("Acme", "999999")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Unknown skill selected"));
        assertThat(mentorProfileRepository.count()).isZero();
    }

    @Test
    void apiPutNeedsACsrfTokenToo() throws Exception {
        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");
        mockMvc.perform(put("/api/mentor/profile").cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON).content(mentorJson("Acme")))
                .andExpect(status().isForbidden());
    }

    @Test
    void menteeApiProfileSearchAndRecommendations() throws Exception {
        User mentor = fixtures.user("m@example.com", "Mia Mentor", RoleName.ROLE_MENTOR, true);
        mentorProfileService.saveOwn(mentor.getId(),
                fixtures.mentorForm("Acme", 6, "Software Development", true, "Java", "Git"));
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Cookie cookie = TestFixtures.login(mockMvc, "s@example.com");

        mockMvc.perform(get("/api/mentee/profile").cookie(cookie)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/mentee/recommendations").cookie(cookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profileExists").value(false));

        String json = "{\"educationLevel\":\"UNDERGRADUATE\",\"yearOfStudy\":2,"
                + "\"targetCategoryId\":" + fixtures.categoryId("Software Development") + ","
                + "\"skillIds\":[" + fixtures.skillId("Java") + "],"
                + "\"interestIds\":[" + fixtures.skillId("Git") + "],\"preferredCommunication\":\"ANY\"}";
        mockMvc.perform(put("/api/mentee/profile").with(csrf()).cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andExpect(jsonPath("$.skills[0]").value("Java"));
        mockMvc.perform(get("/api/mentee/profile").cookie(cookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.interests[0]").value("Git"));

        mockMvc.perform(get("/api/mentee/recommendations").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readyForMatching").value(true))
                .andExpect(jsonPath("$.items[0].mentor.fullName").value("Mia Mentor"))
                .andExpect(jsonPath("$.items[0].percentage").value(100))
                .andExpect(jsonPath("$.items[0].reasons").isNotEmpty())
                .andExpect(jsonPath("$.items[0].breakdown").isNotEmpty());

        mockMvc.perform(get("/api/mentee/mentors").cookie(cookie).param("q", "mia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].fullName").value("Mia Mentor"))
                .andExpect(jsonPath("$.content[0].email").doesNotExist());
        mockMvc.perform(get("/api/mentee/mentors").cookie(cookie).param("q", "nobody"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/mentee/mentors").cookie(cookie).param("minYears", "-1"))
                .andExpect(status().isBadRequest());

        Long id = mentorProfileRepository.findByUserId(mentor.getId()).orElseThrow().getId();
        mockMvc.perform(get("/api/mentee/mentors/" + id).cookie(cookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.company").value("Acme"));
        mockMvc.perform(get("/api/mentee/mentors/987654").cookie(cookie)).andExpect(status().isNotFound());
    }
}
