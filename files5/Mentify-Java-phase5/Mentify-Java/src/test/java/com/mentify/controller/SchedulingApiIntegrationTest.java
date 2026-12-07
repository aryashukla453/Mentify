package com.mentify.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.repository.AvailabilityRepository;
import com.mentify.repository.BookingRepository;
import com.mentify.repository.MentorshipConnectionRepository;
import com.mentify.support.TestFixtures;
import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** REST endpoints for connections, availability and bookings: status codes, JSON shape, ownership and roles. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SchedulingApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TestFixtures fixtures;
    @Autowired private MentorshipConnectionRepository connectionRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private AvailabilityRepository availabilityRepository;

    @AfterEach
    void cleanUp() {
        fixtures.cleanUp();
    }

    private static String bookingJson(LocalDate day, int hour, int minutes) {
        return "{\"startAt\":\"" + day.atTime(hour, 0) + "\",\"durationMinutes\":" + minutes + ",\"topic\":\"Resume\"}";
    }

    private static String windowJson(String day, String from, String to, int slot) {
        return "{\"dayOfWeek\":\"" + day + "\",\"startTime\":\"" + from + "\",\"endTime\":\"" + to + "\",\"slotMinutes\":" + slot + "}";
    }

    @Test
    void anonymousCallsGet401AndWrongRolesGet403AsJson() throws Exception {
        for (String url : new String[] {"/api/mentee/connections", "/api/mentor/connections", "/api/mentor/availability",
                "/api/mentee/bookings", "/api/mentor/bookings"}) {
            mockMvc.perform(get(url)).andExpect(status().isUnauthorized());
        }
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie mentee = TestFixtures.login(mockMvc, "s@example.com");
        Cookie mentor = TestFixtures.login(mockMvc, "m@example.com");

        mockMvc.perform(get("/api/mentor/connections").cookie(mentee)).andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mockMvc.perform(get("/api/mentor/availability").cookie(mentee)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/mentor/bookings").cookie(mentee)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/mentee/connections").cookie(mentor)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/mentee/bookings").cookie(mentor)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/mentee/mentors/1/bookings").with(csrf()).cookie(mentor)
                .contentType(MediaType.APPLICATION_JSON).content(bookingJson(fixtures.futureDate(3), 10, 60)))
                .andExpect(status().isForbidden());
    }

    @Test
    void connectionRequestLifecycleOverRest() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        fixtures.user("s@example.com", "Sam Student", RoleName.ROLE_MENTEE, true);
        Long profileId = fixtures.profileId(mentor);
        Cookie mentee = TestFixtures.login(mockMvc, "s@example.com");
        Cookie mentorCookie = TestFixtures.login(mockMvc, "m@example.com");

        mockMvc.perform(post("/api/mentee/mentors/" + profileId + "/connection").with(csrf()).cookie(mentee)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"introMessage\":\"Hello\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.counterpartName").value("Mia Mentor"));
        // duplicate -> 409 JSON
        mockMvc.perform(post("/api/mentee/mentors/" + profileId + "/connection").with(csrf()).cookie(mentee))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
        // too long a message -> 400
        mockMvc.perform(post("/api/mentee/mentors/" + profileId + "/connection").with(csrf()).cookie(mentee)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"introMessage\":\"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/mentee/connections").cookie(mentee)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/mentor/connections").cookie(mentorCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].counterpartName").value("Sam Student"))
                .andExpect(jsonPath("$[0].canAccept").value(true));

        Long id = connectionRepository.findAll().get(0).getId();
        mockMvc.perform(post("/api/mentor/connections/" + id + "/accept").with(csrf()).cookie(mentorCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACCEPTED"));
        mockMvc.perform(post("/api/mentor/connections/" + id + "/reject").with(csrf()).cookie(mentorCookie))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/mentee/connections/" + id + "/withdraw").with(csrf()).cookie(mentee))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/mentor/connections/987654/accept").with(csrf()).cookie(mentorCookie))
                .andExpect(status().isNotFound());
    }

    @Test
    void otherUsersCannotActOnSomeoneElsesRequest() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        fixtures.mentorWithProfile("m2@example.com", "Other Mentor", true);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        Long id = fixtures.connectionIdPending(mentee, mentor);
        Cookie otherMentor = TestFixtures.login(mockMvc, "m2@example.com");
        Cookie otherMentee = TestFixtures.login(mockMvc, "s2@example.com");

        mockMvc.perform(post("/api/mentor/connections/" + id + "/accept").with(csrf()).cookie(otherMentor)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/mentee/connections/" + id + "/withdraw").with(csrf()).cookie(otherMentee)).andExpect(status().isForbidden());
        assertThat(connectionRepository.findById(id).orElseThrow().getStatus().name()).isEqualTo("PENDING");
    }

    @Test
    void availabilityOverRest() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        fixtures.mentorWithProfile("m2@example.com", "Other Mentor", true);
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");
        Cookie other = TestFixtures.login(mockMvc, "m2@example.com");
        Cookie mentee = TestFixtures.login(mockMvc, "s@example.com");
        LocalDate day = fixtures.futureDate(3);

        mockMvc.perform(post("/api/mentor/availability").with(csrf()).cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                        .content(windowJson(day.getDayOfWeek().name(), "09:00", "13:00", 60)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startTime").value("09:00")).andExpect(jsonPath("$.active").value(true));
        // overlapping, invalid slot length and missing fields -> 400
        mockMvc.perform(post("/api/mentor/availability").with(csrf()).cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                .content(windowJson(day.getDayOfWeek().name(), "12:00", "14:00", 60))).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/mentor/availability").with(csrf()).cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                .content(windowJson(day.plusDays(1).getDayOfWeek().name(), "09:00", "13:00", 20))).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/mentor/availability").with(csrf()).cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                .content("{\"slotMinutes\":60}")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.dayOfWeek").exists());

        mockMvc.perform(get("/api/mentor/availability").cookie(cookie)).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/mentee/mentors/" + fixtures.profileId(mentor) + "/slots").cookie(mentee))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].slots[0].startTime").value("09:00"));
        mockMvc.perform(get("/api/mentee/mentors/987654/slots").cookie(mentee)).andExpect(status().isNotFound());

        Long id = availabilityRepository.findAll().get(0).getId();
        mockMvc.perform(put("/api/mentor/availability/" + id + "/active").param("value", "false").with(csrf()).cookie(other))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/mentor/availability/" + id).with(csrf()).cookie(other)).andExpect(status().isForbidden());
        mockMvc.perform(put("/api/mentor/availability/" + id + "/active").param("value", "false").with(csrf()).cookie(cookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mockMvc.perform(get("/api/mentee/mentors/" + fixtures.profileId(mentor) + "/slots").cookie(mentee))
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(delete("/api/mentor/availability/" + id).with(csrf()).cookie(cookie)).andExpect(status().isNoContent());
        assertThat(availabilityRepository.count()).isZero();
    }

    @Test
    void bookingLifecycleOverRest() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User mentee = fixtures.user("s@example.com", "Sam Student", RoleName.ROLE_MENTEE, true);
        User other = fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        LocalDate day = fixtures.futureDate(3);
        fixtures.addWindow(mentor, day, 9, 13, 60);
        fixtures.connect(mentee, mentor);
        fixtures.connect(other, mentor);
        Long profileId = fixtures.profileId(mentor);
        Cookie menteeCookie = TestFixtures.login(mockMvc, "s@example.com");
        Cookie otherCookie = TestFixtures.login(mockMvc, "s2@example.com");
        Cookie mentorCookie = TestFixtures.login(mockMvc, "m@example.com");
        String url = "/api/mentee/mentors/" + profileId + "/bookings";

        mockMvc.perform(post(url).with(csrf()).cookie(menteeCookie).contentType(MediaType.APPLICATION_JSON).content(bookingJson(day, 10, 60)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REQUESTED"))
                .andExpect(jsonPath("$.startTime").value("10:00")).andExpect(jsonPath("$.endTime").value("11:00"))
                .andExpect(jsonPath("$.counterpartName").value("Mia Mentor"));
        // overlapping -> 409; bad duration / outside availability / missing start -> 400
        mockMvc.perform(post(url).with(csrf()).cookie(otherCookie).contentType(MediaType.APPLICATION_JSON).content(bookingJson(day, 10, 60)))
                .andExpect(status().isConflict());
        mockMvc.perform(post(url).with(csrf()).cookie(otherCookie).contentType(MediaType.APPLICATION_JSON).content(bookingJson(day, 10, 50)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(url).with(csrf()).cookie(otherCookie).contentType(MediaType.APPLICATION_JSON).content(bookingJson(day, 16, 60)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(url).with(csrf()).cookie(otherCookie).contentType(MediaType.APPLICATION_JSON).content("{\"durationMinutes\":60}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.startAt").exists());
        assertThat(bookingRepository.count()).isEqualTo(1);

        Long id = bookingRepository.findAll().get(0).getId();
        mockMvc.perform(get("/api/mentor/bookings").cookie(mentorCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].canConfirm").value(true))
                .andExpect(jsonPath("$[0].counterpartName").value("Sam Student"));
        mockMvc.perform(post("/api/mentor/bookings/" + id + "/confirm").with(csrf()).cookie(otherCookie)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/mentee/bookings/" + id + "/cancel").with(csrf()).cookie(otherCookie)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/mentor/bookings/" + id + "/confirm").with(csrf()).cookie(mentorCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        mockMvc.perform(post("/api/mentor/bookings/" + id + "/complete").with(csrf()).cookie(mentorCookie))
                .andExpect(status().isBadRequest()); // not ended yet
        mockMvc.perform(post("/api/mentee/bookings/" + id + "/cancel").with(csrf()).cookie(menteeCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        mockMvc.perform(post("/api/mentee/bookings/" + id + "/cancel").with(csrf()).cookie(menteeCookie))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/mentee/bookings").cookie(menteeCookie)).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/mentee/bookings").cookie(otherCookie)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void bookingWithoutAnAcceptedConnectionIsForbiddenOverRest() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        LocalDate day = fixtures.futureDate(3);
        fixtures.addWindow(mentor, day, 9, 13, 60);
        Cookie mentee = TestFixtures.login(mockMvc, "s@example.com");
        mockMvc.perform(post("/api/mentee/mentors/" + fixtures.profileId(mentor) + "/bookings").with(csrf()).cookie(mentee)
                        .contentType(MediaType.APPLICATION_JSON).content(bookingJson(day, 10, 60)))
                .andExpect(status().isForbidden());
        assertThat(bookingRepository.count()).isZero();
    }

    @Test
    void restPostsNeedACsrfToken() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Cookie mentee = TestFixtures.login(mockMvc, "s@example.com");
        mockMvc.perform(post("/api/mentee/mentors/" + fixtures.profileId(mentor) + "/connection").cookie(mentee))
                .andExpect(status().isForbidden());
        assertThat(connectionRepository.count()).isZero();
    }
}
