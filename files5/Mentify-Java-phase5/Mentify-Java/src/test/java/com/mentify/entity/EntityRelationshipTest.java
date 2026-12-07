package com.mentify.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mentify.entity.enums.BookingStatus;
import com.mentify.entity.enums.CareerGoal;
import com.mentify.entity.enums.ConnectionStatus;
import com.mentify.entity.enums.ExperienceLevel;
import com.mentify.entity.enums.NotificationType;
import com.mentify.entity.enums.RoleName;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

/**
 * Persists a complete object graph covering every entity and relationship of the schema,
 * clears the persistence context and reads it back, proving the mappings and foreign keys work.
 */
@DataJpaTest
@ActiveProfiles("test")
class EntityRelationshipTest {

    @Autowired
    private TestEntityManager em;

    private User newUser(String email, RoleName roleName) {
        Role role = em.persist(new Role(roleName));
        return em.persist(new User(email, "$2a$10$hashhashhashhashhashhashhashhashhashhashhashhashhash", "Name " + email, role));
    }

    @Test
    void fullGraphPersistsAndReadsBack() {
        Role mentorRole = em.persist(new Role(RoleName.ROLE_MENTOR));
        Role menteeRole = em.persist(new Role(RoleName.ROLE_MENTEE));
        User mentorUser = em.persist(new User("mentor@test.com", "hash", "Mentor One", mentorRole));
        User menteeUser = em.persist(new User("mentee@test.com", "hash", "Mentee One", menteeRole));

        Department dept = em.persist(new Department("Computer Science"));
        Category cat = em.persist(new Category("Software Development"));
        Skill java = em.persist(new Skill("Java"));
        Skill docker = em.persist(new Skill("Docker"));

        MentorProfile mentor = new MentorProfile(mentorUser, "Senior Engineer", "Acme", 8);
        mentor.setDepartment(dept);
        mentor.setCategory(cat);
        mentor.setSkills(Set.of(java, docker));
        mentor.addAvailability(new Availability(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(13, 0), 60));
        em.persist(mentor);

        MenteeProfile mentee = new MenteeProfile(menteeUser);
        mentee.setDepartment(dept);
        mentee.setInterests(Set.of(java));
        em.persist(mentee);

        CareerAssessment assessment = new CareerAssessment(mentee, CareerGoal.PLACEMENT, ExperienceLevel.BEGINNER);
        assessment.setTargetCategory(cat);
        assessment.setTargetSkills(Set.of(java));
        assessment.setPreferredDays(Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY));
        em.persist(assessment);

        MentorshipConnection connection = new MentorshipConnection(mentorUser, menteeUser, "Please mentor me");
        connection.setStatus(ConnectionStatus.ACCEPTED);
        em.persist(connection);

        Booking booking = new Booking(connection,
                LocalDateTime.of(2030, 1, 7, 10, 0), LocalDateTime.of(2030, 1, 7, 11, 0), "Resume review");
        booking.setStatus(BookingStatus.COMPLETED);
        em.persist(booking);

        Conversation conversation = em.persist(new Conversation(connection));
        em.persist(new Message(conversation, menteeUser, "Hello mentor"));
        em.persist(new Review(booking, 5, "Very helpful"));
        em.persist(new Notification(mentorUser, NotificationType.CONNECTION_REQUEST, "New request", "/requests"));

        em.flush();
        em.clear();

        MentorProfile loadedMentor = em.find(MentorProfile.class, mentor.getId());
        assertThat(loadedMentor.getSkills()).extracting(Skill::getName).containsExactlyInAnyOrder("Java", "Docker");
        assertThat(loadedMentor.getAvailability()).hasSize(1);
        assertThat(loadedMentor.getDepartment().getName()).isEqualTo("Computer Science");

        CareerAssessment loadedAssessment = em.find(CareerAssessment.class, assessment.getId());
        assertThat(loadedAssessment.getPreferredDays()).containsExactlyInAnyOrder(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);
        assertThat(loadedAssessment.getTargetSkills()).hasSize(1);

        Booking loadedBooking = em.find(Booking.class, booking.getId());
        assertThat(loadedBooking.getJitsiRoomId()).startsWith("mentify-").hasSize(40);
        assertThat(loadedBooking.isParticipant(mentorUser.getId())).isTrue();
        assertThat(loadedBooking.isParticipant(menteeUser.getId())).isTrue();
        assertThat(loadedBooking.isParticipant(999_999L)).isFalse();
        assertThat(loadedBooking.getCreatedAt()).isNotNull();

        Review loadedReview = em.find(Review.class, em.getEntityManager()
                .createQuery("select r.id from Review r", Long.class).getSingleResult());
        assertThat(loadedReview.getRating()).isEqualTo(5);
    }

    @Test
    void eachBookingGetsADistinctUnguessableRoom() {
        User mentor = newUser("m2@test.com", RoleName.ROLE_MENTOR);
        Role menteeRole = em.persist(new Role(RoleName.ROLE_MENTEE));
        User mentee = em.persist(new User("e2@test.com", "hash", "Mentee Two", menteeRole));
        MentorshipConnection c = em.persist(new MentorshipConnection(mentor, mentee, null));
        Booking a = em.persist(new Booking(c, LocalDateTime.of(2030, 2, 1, 9, 0), LocalDateTime.of(2030, 2, 1, 10, 0), "A"));
        Booking b = em.persist(new Booking(c, LocalDateTime.of(2030, 2, 1, 11, 0), LocalDateTime.of(2030, 2, 1, 12, 0), "B"));
        assertThat(a.getJitsiRoomId()).isNotEqualTo(b.getJitsiRoomId());
    }

    @Test
    void duplicateConnectionPairIsRejectedByUniqueConstraint() {
        User mentor = newUser("m3@test.com", RoleName.ROLE_MENTOR);
        Role menteeRole = em.persist(new Role(RoleName.ROLE_MENTEE));
        User mentee = em.persist(new User("e3@test.com", "hash", "Mentee Three", menteeRole));
        em.persist(new MentorshipConnection(mentor, mentee, "first"));
        em.flush();
        assertThatThrownBy(() -> {
            em.persist(new MentorshipConnection(mentor, mentee, "second"));
            em.flush();
        }).isInstanceOfAny(DataIntegrityViolationException.class, jakarta.persistence.PersistenceException.class);
    }

    @Test
    void secondReviewForSameBookingIsRejected() {
        User mentor = newUser("m4@test.com", RoleName.ROLE_MENTOR);
        Role menteeRole = em.persist(new Role(RoleName.ROLE_MENTEE));
        User mentee = em.persist(new User("e4@test.com", "hash", "Mentee Four", menteeRole));
        MentorshipConnection c = em.persist(new MentorshipConnection(mentor, mentee, null));
        Booking booking = em.persist(new Booking(c, LocalDateTime.of(2030, 3, 1, 9, 0), LocalDateTime.of(2030, 3, 1, 10, 0), "T"));
        em.persist(new Review(booking, 4, "ok"));
        em.flush();
        assertThatThrownBy(() -> {
            em.persist(new Review(booking, 5, "again"));
            em.flush();
        }).isInstanceOfAny(DataIntegrityViolationException.class, jakarta.persistence.PersistenceException.class);
    }
}
