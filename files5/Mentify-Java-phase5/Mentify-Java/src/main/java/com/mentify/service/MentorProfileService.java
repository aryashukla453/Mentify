package com.mentify.service;

import com.mentify.dto.MentorProfileForm;
import com.mentify.dto.MentorProfileView;
import java.util.Optional;

/**
 * The logged-in mentor's own profile. Every method takes the authenticated user's id (from the security
 * context, never from the request), so a mentor can only ever read or change his or her own profile.
 */
public interface MentorProfileService {

    Optional<MentorProfileView> findOwn(Long userId);

    /** Form pre-filled from the saved profile, or an empty form with defaults if none exists yet. */
    MentorProfileForm formFor(Long userId);

    /** Creates the profile on first save, updates it afterwards. Throws ForbiddenOperationException for non-mentors. */
    MentorProfileView saveOwn(Long userId, MentorProfileForm form);
}
