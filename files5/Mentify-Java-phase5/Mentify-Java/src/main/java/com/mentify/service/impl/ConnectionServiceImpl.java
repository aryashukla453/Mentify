package com.mentify.service.impl;

import com.mentify.dto.ConnectionView;
import com.mentify.entity.MentorProfile;
import com.mentify.entity.MentorshipConnection;
import com.mentify.entity.User;
import com.mentify.entity.enums.ConnectionStatus;
import com.mentify.entity.enums.RoleName;
import com.mentify.exception.BadRequestException;
import com.mentify.exception.ConflictException;
import com.mentify.exception.ForbiddenOperationException;
import com.mentify.exception.ResourceNotFoundException;
import com.mentify.mapper.SchedulingMapper;
import com.mentify.repository.MentorProfileRepository;
import com.mentify.repository.MentorshipConnectionRepository;
import com.mentify.repository.UserRepository;
import com.mentify.service.ConnectionService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConnectionServiceImpl implements ConnectionService {

    private final MentorshipConnectionRepository connections;
    private final MentorProfileRepository mentorProfiles;
    private final UserRepository users;
    private final SchedulingMapper mapper;
    private final Clock clock;

    public ConnectionServiceImpl(MentorshipConnectionRepository connections, MentorProfileRepository mentorProfiles,
                                 UserRepository users, SchedulingMapper mapper, Clock clock) {
        this.connections = connections;
        this.mentorProfiles = mentorProfiles;
        this.users = users;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ConnectionView request(Long menteeUserId, Long mentorProfileId, String introMessage) {
        User mentee = users.findById(menteeUserId).orElseThrow(() -> new ResourceNotFoundException("User", menteeUserId));
        if (mentee.getRole().getName() != RoleName.ROLE_MENTEE) {
            throw new ForbiddenOperationException("Only mentees can request mentorship");
        }
        MentorProfile profile = mentorProfiles.findById(mentorProfileId)
                .filter(p -> p.getUser().isEnabled())
                .orElseThrow(() -> new ResourceNotFoundException("Mentor", mentorProfileId));
        if (!profile.isAcceptingRequests()) {
            throw new BadRequestException("This mentor is not accepting new mentees right now");
        }
        User mentor = profile.getUser();
        String message = blankToNull(introMessage);

        Optional<MentorshipConnection> existing = connections.findByMentorIdAndMenteeId(mentor.getId(), menteeUserId);
        MentorshipConnection connection;
        if (existing.isPresent()) {
            connection = existing.get();
            switch (connection.getStatus()) {
                case PENDING -> throw new ConflictException("You already have a pending request to this mentor");
                case ACCEPTED -> throw new ConflictException("You are already connected with this mentor");
                case REJECTED, WITHDRAWN -> {
                    // one row per pair: re-open it instead of creating a duplicate
                    connection.setStatus(ConnectionStatus.PENDING);
                    connection.setIntroMessage(message);
                    connection.setRespondedAt(null);
                }
            }
        } else {
            connection = new MentorshipConnection(mentor, mentee, message);
        }
        try {
            connection = connections.saveAndFlush(connection);
        } catch (DataIntegrityViolationException ex) {
            // two simultaneous requests: the unique (mentor, mentee) constraint decides
            throw new ConflictException("You already have an active request to this mentor");
        }
        return mapper.toConnectionView(connection, false, profile.getId());
    }

    @Override
    @Transactional
    public ConnectionView accept(Long mentorUserId, Long connectionId) {
        return respond(mentorUserId, connectionId, ConnectionStatus.ACCEPTED);
    }

    @Override
    @Transactional
    public ConnectionView reject(Long mentorUserId, Long connectionId) {
        return respond(mentorUserId, connectionId, ConnectionStatus.REJECTED);
    }

    private ConnectionView respond(Long mentorUserId, Long connectionId, ConnectionStatus decision) {
        MentorshipConnection c = load(connectionId);
        if (!c.getMentor().getId().equals(mentorUserId)) {
            throw new ForbiddenOperationException("This request was not sent to you");
        }
        requirePending(c);
        c.setStatus(decision);
        c.setRespondedAt(LocalDateTime.now(clock));
        return mapper.toConnectionView(c, true, null);
    }

    @Override
    @Transactional
    public ConnectionView withdraw(Long menteeUserId, Long connectionId) {
        MentorshipConnection c = load(connectionId);
        if (!c.getMentee().getId().equals(menteeUserId)) {
            throw new ForbiddenOperationException("This request is not yours");
        }
        requirePending(c);
        c.setStatus(ConnectionStatus.WITHDRAWN);
        c.setRespondedAt(LocalDateTime.now(clock));
        return mapper.toConnectionView(c, false, profileIdOf(c.getMentor()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConnectionView> incoming(Long mentorUserId) {
        return connections.findByMentorIdOrderByCreatedAtDesc(mentorUserId).stream()
                .map(c -> mapper.toConnectionView(c, true, null))
                .sorted((a, b) -> Boolean.compare(!a.isCanAccept(), !b.isCanAccept())) // pending first, stable otherwise
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConnectionView> outgoing(Long menteeUserId) {
        return connections.findByMenteeIdOrderByCreatedAtDesc(menteeUserId).stream()
                .map(c -> mapper.toConnectionView(c, false, profileIdOf(c.getMentor())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConnectionView> between(Long menteeUserId, Long mentorProfileId) {
        return mentorProfiles.findById(mentorProfileId)
                .flatMap(p -> connections.findByMentorIdAndMenteeId(p.getUser().getId(), menteeUserId)
                        .map(c -> mapper.toConnectionView(c, false, p.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public long pendingCount(Long mentorUserId) {
        return connections.countByMentorIdAndStatus(mentorUserId, ConnectionStatus.PENDING);
    }

    private MentorshipConnection load(Long id) {
        return connections.findById(id).orElseThrow(() -> new ResourceNotFoundException("Connection", id));
    }

    private static void requirePending(MentorshipConnection c) {
        if (c.getStatus() != ConnectionStatus.PENDING) {
            throw new ConflictException("This request is already " + c.getStatus().name().toLowerCase());
        }
    }

    private Long profileIdOf(User mentor) {
        return mentorProfiles.findByUserId(mentor.getId()).map(MentorProfile::getId).orElse(null);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
