package com.mentify.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.hasProperty;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.mentify.entity.Booking;
import com.mentify.entity.MentorshipConnection;
import com.mentify.entity.User;
import com.mentify.entity.enums.BookingStatus;
import com.mentify.entity.enums.ConnectionStatus;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * JSP page controllers for connections, availability and bookings through the real security chain:
 * role access, CSRF, ownership (other users' ids in the URL), the full request -> accept -> book -> confirm flow.
 * (JSP bodies are not rendered by MockMvc; view names, models, redirects and flash attributes are checked.)
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SchedulingPagesIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TestFixtures fixtures;
    @Autowired private MentorshipConnectionRepository connectionRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private AvailabilityRepository availabilityRepository;

    @AfterEach
    void cleanUp() {
        fixtures.cleanUp();
    }

    // ---------- access control ----------

    @Test
    void anonymousUsersAreSentToLogin() throws Exception {
        for (String url : new String[] {"/mentor/requests", "/mentor/availability", "/mentor/bookings",
                "/mentee/connections", "/mentee/bookings", "/mentee/mentors/1/book"}) {
            mockMvc.perform(get(url)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        }
    }

    @Test
    void menteesCannotUseMentorPagesAndMentorsCannotUseMenteePages() throws Exception {
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        fixtures.user("m@example.com", RoleName.ROLE_MENTOR);
        Cookie mentee = TestFixtures.login(mockMvc, "s@example.com");
        Cookie mentor = TestFixtures.login(mockMvc, "m@example.com");

        for (String url : new String[] {"/mentor/requests", "/mentor/availability", "/mentor/bookings"}) {
            mockMvc.perform(get(url).cookie(mentee)).andExpect(status().isForbidden());
        }
        mockMvc.perform(post("/mentor/requests/1/accept").with(csrf()).cookie(mentee)).andExpect(status().isForbidden());
        mockMvc.perform(post("/mentor/bookings/1/confirm").with(csrf()).cookie(mentee)).andExpect(status().isForbidden());
        mockMvc.perform(post("/mentor/availability").with(csrf()).cookie(mentee)).andExpect(status().isForbidden());

        for (String url : new String[] {"/mentee/connections", "/mentee/bookings", "/mentee/mentors/1/book"}) {
            mockMvc.perform(get(url).cookie(mentor)).andExpect(status().isForbidden());
        }
        mockMvc.perform(post("/mentee/mentors/1/request").with(csrf()).cookie(mentor)).andExpect(status().isForbidden());
        mockMvc.perform(post("/mentee/connections/1/withdraw").with(csrf()).cookie(mentor)).andExpect(status().isForbidden());
        mockMvc.perform(post("/mentee/mentors/1/book").with(csrf()).cookie(mentor)).andExpect(status().isForbidden());
    }

    @Test
    void stateChangingPostsNeedACsrfToken() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Cookie mentee = TestFixtures.login(mockMvc, "s@example.com");
        mockMvc.perform(post("/mentee/mentors/" + fixtures.profileId(mentor) + "/request").cookie(mentee))
                .andExpect(status().isForbidden());
        assertThat(connectionRepository.count()).isZero();
    }

    // ---------- the whole flow ----------

    @Test
    void requestAcceptBookConfirmFlow() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User mentee = fixtures.user("s@example.com", "Sam Student", RoleName.ROLE_MENTEE, true);
        Long profileId = fixtures.profileId(mentor);
        LocalDate day = fixtures.futureDate(3);
        fixtures.addWindow(mentor, day, 9, 13, 60);
        Cookie mentorCookie = TestFixtures.login(mockMvc, "m@example.com");
        Cookie menteeCookie = TestFixtures.login(mockMvc, "s@example.com");

        // before any request the detail page offers no connection and booking is refused
        mockMvc.perform(get("/mentee/mentors/" + profileId).cookie(menteeCookie))
                .andExpect(status().isOk()).andExpect(view().name("mentee/mentor-detail"))
                .andExpect(model().attributeDoesNotExist("connection"));
        mockMvc.perform(get("/mentee/mentors/" + profileId + "/book").cookie(menteeCookie))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentee/mentors/" + profileId))
                .andExpect(flash().attributeExists("errorMessage"));

        // mentee requests mentorship
        mockMvc.perform(post("/mentee/mentors/" + profileId + "/request").with(csrf()).cookie(menteeCookie)
                        .param("introMessage", "I would like to learn backend development"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentee/mentors/" + profileId))
                .andExpect(flash().attributeExists("successMessage"));
        MentorshipConnection connection = connectionRepository.findByMentorIdAndMenteeId(mentor.getId(), mentee.getId()).orElseThrow();
        assertThat(connection.getStatus()).isEqualTo(ConnectionStatus.PENDING);

        // a second request is refused with a message and creates nothing
        mockMvc.perform(post("/mentee/mentors/" + profileId + "/request").with(csrf()).cookie(menteeCookie))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));
        assertThat(connectionRepository.count()).isEqualTo(1);

        mockMvc.perform(get("/mentee/mentors/" + profileId).cookie(menteeCookie))
                .andExpect(model().attribute("connection", hasProperty("status", is("PENDING"))));
        mockMvc.perform(get("/mentee/connections").cookie(menteeCookie))
                .andExpect(status().isOk()).andExpect(view().name("mentee/connections"))
                .andExpect(model().attribute("connections", hasSize(1)));

        // booking is still refused while the request is pending
        mockMvc.perform(get("/mentee/mentors/" + profileId + "/book").cookie(menteeCookie))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));

        // mentor sees and accepts it
        mockMvc.perform(get("/mentor/requests").cookie(mentorCookie))
                .andExpect(status().isOk()).andExpect(view().name("mentor/requests"))
                .andExpect(model().attribute("connections", hasSize(1)));
        mockMvc.perform(post("/mentor/requests/" + connection.getId() + "/accept").with(csrf()).cookie(mentorCookie))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentor/requests"))
                .andExpect(flash().attributeExists("successMessage"));
        assertThat(connectionRepository.findById(connection.getId()).orElseThrow().getStatus()).isEqualTo(ConnectionStatus.ACCEPTED);

        // booking page lists free slots
        mockMvc.perform(get("/mentee/mentors/" + profileId + "/book").cookie(menteeCookie))
                .andExpect(status().isOk()).andExpect(view().name("mentee/book"))
                .andExpect(model().attributeExists("days", "durations", "mentor", "form"));

        // mentee books 10:00 on the mentor's day
        mockMvc.perform(post("/mentee/mentors/" + profileId + "/book").with(csrf()).cookie(menteeCookie)
                        .param("startAt", day.atTime(10, 0).toString()).param("durationMinutes", "60")
                        .param("topic", "Resume review"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentee/bookings"))
                .andExpect(flash().attributeExists("successMessage"));
        Booking booking = bookingRepository.findByMenteeIdOrderByStartAtDesc(mentee.getId()).get(0);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.REQUESTED);
        assertThat(booking.getStartAt()).isEqualTo(day.atTime(10, 0));

        mockMvc.perform(get("/mentee/bookings").cookie(menteeCookie))
                .andExpect(status().isOk()).andExpect(view().name("mentee/bookings"))
                .andExpect(model().attribute("bookings", hasSize(1)));

        // mentor confirms
        mockMvc.perform(get("/mentor/bookings").cookie(mentorCookie))
                .andExpect(status().isOk()).andExpect(view().name("mentor/bookings"))
                .andExpect(model().attribute("bookings", hasSize(1)));
        mockMvc.perform(post("/mentor/bookings/" + booking.getId() + "/confirm").with(csrf()).cookie(mentorCookie))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentor/bookings"))
                .andExpect(flash().attributeExists("successMessage"));
        assertThat(bookingRepository.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.CONFIRMED);

        // mentee cancels
        mockMvc.perform(post("/mentee/bookings/" + booking.getId() + "/cancel").with(csrf()).cookie(menteeCookie))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentee/bookings"));
        assertThat(bookingRepository.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void mentorCanRejectAndMenteeCanWithdraw() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        User mentee2 = fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        Long profileId = fixtures.profileId(mentor);
        Cookie mentorCookie = TestFixtures.login(mockMvc, "m@example.com");
        Cookie menteeCookie = TestFixtures.login(mockMvc, "s@example.com");
        Cookie mentee2Cookie = TestFixtures.login(mockMvc, "s2@example.com");

        mockMvc.perform(post("/mentee/mentors/" + profileId + "/request").with(csrf()).cookie(menteeCookie));
        mockMvc.perform(post("/mentee/mentors/" + profileId + "/request").with(csrf()).cookie(mentee2Cookie));
        Long id1 = connectionRepository.findByMentorIdAndMenteeId(mentor.getId(), mentee.getId()).orElseThrow().getId();
        Long id2 = connectionRepository.findByMentorIdAndMenteeId(mentor.getId(), mentee2.getId()).orElseThrow().getId();

        mockMvc.perform(post("/mentor/requests/" + id1 + "/reject").with(csrf()).cookie(mentorCookie))
                .andExpect(status().is3xxRedirection());
        assertThat(connectionRepository.findById(id1).orElseThrow().getStatus()).isEqualTo(ConnectionStatus.REJECTED);

        mockMvc.perform(post("/mentee/connections/" + id2 + "/withdraw").with(csrf()).cookie(mentee2Cookie))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentee/connections"));
        assertThat(connectionRepository.findById(id2).orElseThrow().getStatus()).isEqualTo(ConnectionStatus.WITHDRAWN);
    }

    // ---------- ownership: ids in the URL never grant access ----------

    @Test
    void usersCannotActOnOtherUsersRequestsOrBookings() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User otherMentor = fixtures.mentorWithProfile("m2@example.com", "Other Mentor", true);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        LocalDate day = fixtures.futureDate(3);
        fixtures.addWindow(mentor, day, 9, 13, 60);
        Long connectionId = fixtures.connect(mentee, mentor);
        Cookie owner = TestFixtures.login(mockMvc, "s@example.com");
        Cookie otherMentee = TestFixtures.login(mockMvc, "s2@example.com");
        Cookie otherMentorCookie = TestFixtures.login(mockMvc, "m2@example.com");

        mockMvc.perform(post("/mentee/mentors/" + fixtures.profileId(mentor) + "/book").with(csrf()).cookie(owner)
                .param("startAt", day.atTime(11, 0).toString()).param("durationMinutes", "60"));
        Booking booking = bookingRepository.findByMenteeIdOrderByStartAtDesc(mentee.getId()).get(0);

        // another mentee cannot withdraw / cancel / book through the first mentee's records
        mockMvc.perform(post("/mentee/connections/" + connectionId + "/withdraw").with(csrf()).cookie(otherMentee))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));
        mockMvc.perform(post("/mentee/bookings/" + booking.getId() + "/cancel").with(csrf()).cookie(otherMentee))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));
        mockMvc.perform(get("/mentee/mentors/" + fixtures.profileId(mentor) + "/book").cookie(otherMentee))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));

        // another mentor cannot accept / confirm / reject / complete / cancel them
        mockMvc.perform(post("/mentor/requests/" + connectionId + "/reject").with(csrf()).cookie(otherMentorCookie))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));
        mockMvc.perform(post("/mentor/bookings/" + booking.getId() + "/confirm").with(csrf()).cookie(otherMentorCookie))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));
        mockMvc.perform(post("/mentor/bookings/" + booking.getId() + "/cancel").with(csrf()).cookie(otherMentorCookie))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));
        mockMvc.perform(post("/mentor/bookings/" + booking.getId() + "/complete").with(csrf()).cookie(otherMentorCookie))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));

        assertThat(connectionRepository.findById(connectionId).orElseThrow().getStatus()).isEqualTo(ConnectionStatus.ACCEPTED);
        assertThat(bookingRepository.findById(booking.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.REQUESTED);

        // lists only contain the user's own records
        mockMvc.perform(get("/mentee/bookings").cookie(otherMentee)).andExpect(model().attribute("bookings", hasSize(0)));
        mockMvc.perform(get("/mentor/bookings").cookie(otherMentorCookie)).andExpect(model().attribute("bookings", hasSize(0)));
        mockMvc.perform(get("/mentor/requests").cookie(otherMentorCookie)).andExpect(model().attribute("connections", hasSize(0)));
        assertThat(otherMentor.getId()).isNotNull();
    }

    // ---------- booking form validation and conflicts ----------

    @Test
    void invalidBookingFormsAreShownAgainWithMessages() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        LocalDate day = fixtures.futureDate(3);
        fixtures.addWindow(mentor, day, 9, 13, 60);
        fixtures.connect(mentee, mentor);
        Cookie cookie = TestFixtures.login(mockMvc, "s@example.com");
        String url = "/mentee/mentors/" + fixtures.profileId(mentor) + "/book";

        mockMvc.perform(post(url).with(csrf()).cookie(cookie).param("durationMinutes", "60"))
                .andExpect(status().isOk()).andExpect(view().name("mentee/book"))
                .andExpect(model().attribute("errors", hasKey("startAt")));
        mockMvc.perform(post(url).with(csrf()).cookie(cookie)
                        .param("startAt", day.atTime(15, 0).toString()).param("durationMinutes", "60"))
                .andExpect(status().isOk()).andExpect(model().attribute("errors", hasKey("form")));
        mockMvc.perform(post(url).with(csrf()).cookie(cookie)
                        .param("startAt", day.atTime(10, 0).toString()).param("durationMinutes", "50"))
                .andExpect(status().isOk()).andExpect(model().attribute("errors", hasKey("form")));
        mockMvc.perform(post(url).with(csrf()).cookie(cookie)
                        .param("startAt", "not-a-date").param("durationMinutes", "60"))
                .andExpect(status().isOk()).andExpect(model().attribute("errors", hasKey("startAt")));
        assertThat(bookingRepository.count()).isZero();
    }

    @Test
    void doubleBookingTheSameSlotIsRefusedWithAMessage() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User first = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        User second = fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        LocalDate day = fixtures.futureDate(3);
        fixtures.addWindow(mentor, day, 9, 13, 60);
        fixtures.connect(first, mentor);
        fixtures.connect(second, mentor);
        Cookie c1 = TestFixtures.login(mockMvc, "s@example.com");
        Cookie c2 = TestFixtures.login(mockMvc, "s2@example.com");
        String url = "/mentee/mentors/" + fixtures.profileId(mentor) + "/book";

        mockMvc.perform(post(url).with(csrf()).cookie(c1).param("startAt", day.atTime(10, 0).toString()).param("durationMinutes", "60"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post(url).with(csrf()).cookie(c2).param("startAt", day.atTime(10, 0).toString()).param("durationMinutes", "60"))
                .andExpect(status().isOk()).andExpect(view().name("mentee/book"))
                .andExpect(model().attribute("errors", hasKey("form")));
        assertThat(bookingRepository.count()).isEqualTo(1);
    }

    // ---------- availability page ----------

    @Test
    void mentorManagesAvailabilityThroughThePage() throws Exception {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        Cookie cookie = TestFixtures.login(mockMvc, "m@example.com");

        mockMvc.perform(get("/mentor/availability").cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("mentor/availability"))
                .andExpect(model().attributeExists("windows", "days", "slotOptions", "form"));

        mockMvc.perform(post("/mentor/availability").with(csrf()).cookie(cookie)
                        .param("dayOfWeek", "TUESDAY").param("startTime", "10:00").param("endTime", "13:00")
                        .param("slotMinutes", "60"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentor/availability"));
        assertThat(availabilityRepository.count()).isEqualTo(1);

        // overlapping, reversed and incomplete windows are shown again with messages
        mockMvc.perform(post("/mentor/availability").with(csrf()).cookie(cookie)
                        .param("dayOfWeek", "TUESDAY").param("startTime", "12:00").param("endTime", "14:00")
                        .param("slotMinutes", "60"))
                .andExpect(status().isOk()).andExpect(view().name("mentor/availability"))
                .andExpect(model().attribute("errors", hasKey("form")));
        mockMvc.perform(post("/mentor/availability").with(csrf()).cookie(cookie)
                        .param("dayOfWeek", "WEDNESDAY").param("startTime", "15:00").param("endTime", "14:00")
                        .param("slotMinutes", "60"))
                .andExpect(status().isOk()).andExpect(model().attribute("errors", hasKey("form")));
        mockMvc.perform(post("/mentor/availability").with(csrf()).cookie(cookie).param("slotMinutes", "60"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("errors", hasKey("dayOfWeek")))
                .andExpect(model().attribute("errors", hasKey("startTime")));
        assertThat(availabilityRepository.count()).isEqualTo(1);

        Long id = availabilityRepository.findAll().get(0).getId();
        mockMvc.perform(post("/mentor/availability/" + id + "/disable").with(csrf()).cookie(cookie))
                .andExpect(status().is3xxRedirection());
        assertThat(availabilityRepository.findById(id).orElseThrow().isActive()).isFalse();
        mockMvc.perform(post("/mentor/availability/" + id + "/enable").with(csrf()).cookie(cookie))
                .andExpect(status().is3xxRedirection());
        assertThat(availabilityRepository.findById(id).orElseThrow().isActive()).isTrue();
        mockMvc.perform(post("/mentor/availability/" + id + "/delete").with(csrf()).cookie(cookie))
                .andExpect(status().is3xxRedirection());
        assertThat(availabilityRepository.count()).isZero();
        assertThat(mentor.getId()).isNotNull();
    }

    @Test
    void aMentorCannotChangeAnotherMentorsAvailability() throws Exception {
        User owner = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        fixtures.mentorWithProfile("m2@example.com", "Other Mentor", true);
        fixtures.addWindow(owner, fixtures.futureDate(3), 9, 13, 60);
        Long id = availabilityRepository.findAll().get(0).getId();
        Cookie other = TestFixtures.login(mockMvc, "m2@example.com");

        mockMvc.perform(post("/mentor/availability/" + id + "/delete").with(csrf()).cookie(other))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));
        mockMvc.perform(post("/mentor/availability/" + id + "/disable").with(csrf()).cookie(other))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorMessage"));
        assertThat(availabilityRepository.findById(id).orElseThrow().isActive()).isTrue();
    }

    @Test
    void dashboardsStillRenderWithThePhase5Additions() throws Exception {
        fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        mockMvc.perform(get("/mentor/dashboard").cookie(TestFixtures.login(mockMvc, "m@example.com")))
                .andExpect(status().isOk()).andExpect(model().attribute("pendingRequests", is(0L)));
        mockMvc.perform(get("/mentee/dashboard").cookie(TestFixtures.login(mockMvc, "s@example.com")))
                .andExpect(status().isOk());
    }
}
