package com.mentify.service;

import com.mentify.dto.MenteeProfileForm;
import com.mentify.dto.MenteeProfileView;
import java.util.Optional;

/** The logged-in mentee's own profile; same ownership rule as MentorProfileService. */
public interface MenteeProfileService {

    Optional<MenteeProfileView> findOwn(Long userId);

    MenteeProfileForm formFor(Long userId);

    /** Creates the profile on first save, updates it afterwards. Throws ForbiddenOperationException for non-mentees. */
    MenteeProfileView saveOwn(Long userId, MenteeProfileForm form);
}
