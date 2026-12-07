package com.mentify.service;

import com.mentify.dto.MentorProfileView;
import com.mentify.dto.MentorSearchCriteria;
import com.mentify.dto.PageResult;

public interface MentorDiscoveryService {

    /** Searches and filters mentors, 9 per page. */
    PageResult<MentorProfileView> search(MentorSearchCriteria criteria);

    /** Mentor details; throws ResourceNotFoundException if the profile does not exist or the account is disabled. */
    MentorProfileView getMentor(Long profileId);
}
