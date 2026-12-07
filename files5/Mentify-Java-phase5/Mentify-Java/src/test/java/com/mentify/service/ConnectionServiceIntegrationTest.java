package com.mentify.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mentify.dto.ConnectionView;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.exception.BadRequestException;
import com.mentify.exception.ConflictException;
import com.mentify.exception.ForbiddenOperationException;
import com.mentify.exception.ResourceNotFoundException;
import com.mentify.repository.MentorshipConnectionRepository;
import com.mentify.support.TestFixtures;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Mentorship request lifecycle against the real context and H2: duplicates, ownership, accept/reject/withdraw. */
@SpringBootTest
@ActiveProfiles("test")
class ConnectionServiceIntegrationTest {

    @Autowired private ConnectionService connectionService;
    @Autowired private MentorshipConnectionRepository connectionRepository;
    @Autowired private TestFixtures fixtures;

    @AfterEach
    void cleanUp() {
        fixtures.cleanUp();
    }

    @Test
    void menteeRequestCreatesAPendingRequestVisibleToBothParties() {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User mentee = fixtures.user("s@example.com", "Sam Student", RoleName.ROLE_MENTEE, true);

        ConnectionView created = connectionService.request(mentee.getId(), fixtures.profileId(mentor), "  Please mentor me  ");

        assertThat(created.getStatus()).isEqualTo("PENDING");
        assertThat(created.getCounterpartName()).isEqualTo("Mia Mentor");
        assertThat(created.getIntroMessage()).isEqualTo("Please mentor me");
        assertThat(created.isCanWithdraw()).isTrue();
        assertThat(connectionService.outgoing(mentee.getId())).hasSize(1);
        assertThat(connectionService.incoming(mentor.getId())).hasSize(1);
        assertThat(connectionService.incoming(mentor.getId()).get(0).getCounterpartName()).isEqualTo("Sam Student");
        assertThat(connectionService.incoming(mentor.getId()).get(0).isCanAccept()).isTrue();
        assertThat(connectionService.pendingCount(mentor.getId())).isEqualTo(1);
    }

    @Test
    void duplicateActiveRequestsAreRejectedAndOnlyOneRowExists() {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Long profileId = fixtures.profileId(mentor);

        Long id = connectionService.request(mentee.getId(), profileId, null).getId();
        assertThatThrownBy(() -> connectionService.request(mentee.getId(), profileId, null))
                .isInstanceOf(ConflictException.class).hasMessageContaining("pending");

        connectionService.accept(mentor.getId(), id);
        assertThatThrownBy(() -> connectionService.request(mentee.getId(), profileId, null))
                .isInstanceOf(ConflictException.class).hasMessageContaining("already connected");
        assertThat(connectionRepository.count()).isEqualTo(1);
    }

    @Test
    void mentorAcceptsAndTheDecisionCannotBeChangedAgain() {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Long id = connectionService.request(mentee.getId(), fixtures.profileId(mentor), null).getId();

        ConnectionView accepted = connectionService.accept(mentor.getId(), id);
        assertThat(accepted.getStatus()).isEqualTo("ACCEPTED");
        assertThat(accepted.getRespondedAt()).isNotEmpty();
        assertThat(connectionService.pendingCount(mentor.getId())).isZero();
        assertThat(connectionService.between(mentee.getId(), fixtures.profileId(mentor)).orElseThrow().isCanBook()).isTrue();

        assertThatThrownBy(() -> connectionService.accept(mentor.getId(), id)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> connectionService.reject(mentor.getId(), id)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> connectionService.withdraw(mentee.getId(), id)).isInstanceOf(ConflictException.class);
    }

    @Test
    void rejectedRequestCanBeSentAgainAndReusesTheSameRow() {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Long profileId = fixtures.profileId(mentor);
        Long id = connectionService.request(mentee.getId(), profileId, "first").getId();

        assertThat(connectionService.reject(mentor.getId(), id).getStatus()).isEqualTo("REJECTED");
        assertThat(connectionService.between(mentee.getId(), profileId).orElseThrow().isCanBook()).isFalse();

        ConnectionView again = connectionService.request(mentee.getId(), profileId, "second try");
        assertThat(again.getId()).isEqualTo(id);
        assertThat(again.getStatus()).isEqualTo("PENDING");
        assertThat(again.getIntroMessage()).isEqualTo("second try");
        assertThat(again.getRespondedAt()).isEmpty();
        assertThat(connectionRepository.count()).isEqualTo(1);
    }

    @Test
    void menteeCanWithdrawAPendingRequestAndThenRequestAgain() {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        Long profileId = fixtures.profileId(mentor);
        Long id = connectionService.request(mentee.getId(), profileId, null).getId();

        ConnectionView withdrawn = connectionService.withdraw(mentee.getId(), id);
        assertThat(withdrawn.getStatus()).isEqualTo("WITHDRAWN");
        assertThat(withdrawn.isCanWithdraw()).isFalse();
        assertThat(connectionService.pendingCount(mentor.getId())).isZero();

        assertThat(connectionService.request(mentee.getId(), profileId, null).getStatus()).isEqualTo("PENDING");
        assertThat(connectionRepository.count()).isEqualTo(1);
    }

    @Test
    void onlyTheOwnersMayActOnARequest() {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User otherMentor = fixtures.mentorWithProfile("m2@example.com", "Other Mentor", true);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        User otherMentee = fixtures.user("s2@example.com", RoleName.ROLE_MENTEE);
        Long id = connectionService.request(mentee.getId(), fixtures.profileId(mentor), null).getId();

        assertThatThrownBy(() -> connectionService.accept(otherMentor.getId(), id)).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> connectionService.reject(otherMentor.getId(), id)).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> connectionService.accept(mentee.getId(), id)).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> connectionService.withdraw(otherMentee.getId(), id)).isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> connectionService.withdraw(mentor.getId(), id)).isInstanceOf(ForbiddenOperationException.class);
        assertThat(connectionRepository.findById(id).orElseThrow().getStatus().name()).isEqualTo("PENDING");
        assertThat(connectionService.outgoing(otherMentee.getId())).isEmpty();
        assertThat(connectionService.incoming(otherMentor.getId())).isEmpty();
    }

    @Test
    void invalidTargetsAndRolesAreRefused() {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User busyMentor = fixtures.mentorWithProfile("busy@example.com", "Busy Mentor", false);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);

        assertThatThrownBy(() -> connectionService.request(mentee.getId(), fixtures.profileId(busyMentor), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("not accepting");
        assertThatThrownBy(() -> connectionService.request(mentee.getId(), 987_654L, null))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> connectionService.request(mentor.getId(), fixtures.profileId(busyMentor), null))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> connectionService.accept(mentor.getId(), 987_654L))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(connectionRepository.count()).isZero();
    }

    @Test
    void disabledMentorsCannotBeRequested() {
        User gone = fixtures.mentorWithProfile("gone@example.com", "Gone Mentor", true);
        Long profileId = fixtures.profileId(gone);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        fixtures.disable(gone);
        assertThatThrownBy(() -> connectionService.request(mentee.getId(), profileId, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void betweenIsEmptyWhenThereIsNoRelationship() {
        User mentor = fixtures.mentorWithProfile("m@example.com", "Mia Mentor", true);
        User mentee = fixtures.user("s@example.com", RoleName.ROLE_MENTEE);
        assertThat(connectionService.between(mentee.getId(), fixtures.profileId(mentor))).isEmpty();
    }
}
