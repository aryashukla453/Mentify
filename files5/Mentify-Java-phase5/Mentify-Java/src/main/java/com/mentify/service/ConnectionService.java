package com.mentify.service;

import com.mentify.dto.ConnectionView;
import java.util.List;
import java.util.Optional;

/**
 * Mentorship requests: PENDING -> ACCEPTED | REJECTED (mentor) or WITHDRAWN (mentee).
 * Every method receives the authenticated user's id from the security context, never an id from the browser.
 * One row exists per mentor/mentee pair; a REJECTED or WITHDRAWN request can be re-opened (back to PENDING).
 */
public interface ConnectionService {

    /** Mentee asks a mentor (identified by mentor profile id) for mentorship. Duplicate active requests are refused (409). */
    ConnectionView request(Long menteeUserId, Long mentorProfileId, String introMessage);

    /** Mentor accepts a PENDING request addressed to him/her. */
    ConnectionView accept(Long mentorUserId, Long connectionId);

    /** Mentor rejects a PENDING request addressed to him/her. */
    ConnectionView reject(Long mentorUserId, Long connectionId);

    /** Mentee withdraws his/her own PENDING request. */
    ConnectionView withdraw(Long menteeUserId, Long connectionId);

    List<ConnectionView> incoming(Long mentorUserId);

    List<ConnectionView> outgoing(Long menteeUserId);

    /** The mentee's connection with one mentor, if any (used by the mentor detail page). */
    Optional<ConnectionView> between(Long menteeUserId, Long mentorProfileId);

    long pendingCount(Long mentorUserId);
}
