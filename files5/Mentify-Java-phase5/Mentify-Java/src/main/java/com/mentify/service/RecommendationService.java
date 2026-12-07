package com.mentify.service;

import com.mentify.dto.RecommendationResult;

public interface RecommendationService {

    /** Ranked mentor recommendations for the mentee with this user id (best first, at most limit entries). */
    RecommendationResult recommendFor(Long menteeUserId, int limit);
}
