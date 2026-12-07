package com.mentify.controller.api;

import com.mentify.dto.MentorProfileView;
import com.mentify.dto.MentorSearchCriteria;
import com.mentify.dto.PageResult;
import com.mentify.dto.RecommendationResult;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.MentorDiscoveryService;
import com.mentify.service.RecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mentee")
@Tag(name = "Mentor discovery", description = "Search mentors, view details, get recommendations (ROLE_MENTEE)")
public class MentorDiscoveryApiController {

    private final MentorDiscoveryService discoveryService;
    private final RecommendationService recommendationService;

    public MentorDiscoveryApiController(MentorDiscoveryService discoveryService,
                                        RecommendationService recommendationService) {
        this.discoveryService = discoveryService;
        this.recommendationService = recommendationService;
    }

    @Operation(summary = "Search mentors: q, categoryId, skillIds, minYears, availability=available|all, sort=experience|rating|name, page")
    @GetMapping("/mentors")
    public PageResult<MentorProfileView> search(@Valid @ModelAttribute MentorSearchCriteria criteria) {
        return discoveryService.search(criteria);
    }

    @Operation(summary = "Mentor details")
    @GetMapping("/mentors/{id}")
    public MentorProfileView details(@PathVariable Long id) {
        return discoveryService.getMentor(id);
    }

    @Operation(summary = "Ranked mentor recommendations with the score explanation (rule-based, not AI)")
    @GetMapping("/recommendations")
    public RecommendationResult recommendations(@AuthenticationPrincipal AuthenticatedUser user,
                                                @RequestParam(defaultValue = "10") int limit) {
        return recommendationService.recommendFor(user.getId(), Math.min(Math.max(limit, 1), 50));
    }
}
