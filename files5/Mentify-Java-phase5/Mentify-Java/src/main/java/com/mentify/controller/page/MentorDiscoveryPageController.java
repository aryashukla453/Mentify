package com.mentify.controller.page;

import com.mentify.dto.MentorSearchCriteria;
import com.mentify.service.ConnectionService;
import com.mentify.service.MentorDiscoveryService;
import com.mentify.service.RecommendationService;
import com.mentify.service.ReferenceDataService;
import com.mentify.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.util.UriComponentsBuilder;

/** Mentor discovery (search, filter, paging), mentor details and recommendations - all for mentees. */
@Controller
public class MentorDiscoveryPageController {

    private final MentorDiscoveryService discoveryService;
    private final RecommendationService recommendationService;
    private final ReferenceDataService referenceData;
    private final ConnectionService connectionService;

    public MentorDiscoveryPageController(MentorDiscoveryService discoveryService,
                                         RecommendationService recommendationService,
                                         ReferenceDataService referenceData,
                                         ConnectionService connectionService) {
        this.connectionService = connectionService;
        this.discoveryService = discoveryService;
        this.recommendationService = recommendationService;
        this.referenceData = referenceData;
    }

    @GetMapping("/mentee/mentors")
    public String discover(@Valid @ModelAttribute("criteria") MentorSearchCriteria criteria,
                           BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            // invalid filter values: show a message and fall back to the default search
            model.addAttribute("errorMessage", "Some filters were invalid and have been reset.");
            criteria = new MentorSearchCriteria();
            model.addAttribute("criteria", criteria);
        }
        model.addAttribute("result", discoveryService.search(criteria));
        model.addAttribute("categories", referenceData.categories());
        model.addAttribute("allSkills", referenceData.skills());
        model.addAttribute("queryString", queryString(criteria));
        return "mentee/mentors";
    }

    @GetMapping("/mentee/mentors/{id}")
    public String details(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id, Model model) {
        model.addAttribute("mentor", discoveryService.getMentor(id));
        // null when the mentee has never contacted this mentor; drives the Request / Withdraw / Book buttons
        model.addAttribute("connection", connectionService.between(user.getId(), id).orElse(null));
        return "mentee/mentor-detail";
    }

    @GetMapping("/mentee/recommendations")
    public String recommendations(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("recommendations", recommendationService.recommendFor(user.getId(), 10));
        return "mentee/recommendations";
    }

    /** The current filters as an encoded query string (without the page number) for the paging links. */
    static String queryString(MentorSearchCriteria c) {
        UriComponentsBuilder b = UriComponentsBuilder.newInstance();
        if (c.getQ() != null && !c.getQ().isBlank()) {
            b.queryParam("q", c.getQ().trim());
        }
        if (c.getCategoryId() != null) {
            b.queryParam("categoryId", c.getCategoryId());
        }
        c.getSkillIds().forEach(id -> b.queryParam("skillIds", id));
        if (c.getMinYears() != null) {
            b.queryParam("minYears", c.getMinYears());
        }
        b.queryParam("availability", c.getAvailability());
        b.queryParam("sort", c.getSort());
        String qs = b.build().encode().getQuery();
        return qs == null ? "" : qs;
    }
}
