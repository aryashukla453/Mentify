package com.mentify.controller.page;

import com.mentify.security.AuthenticatedUser;
import com.mentify.service.ConnectionService;
import com.mentify.service.MenteeProfileService;
import com.mentify.service.MentorProfileService;
import com.mentify.service.RecommendationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Role dashboards. Access is enforced by SecurityConfig URL rules (/mentee/**, /mentor/**, /admin/**). */
@Controller
public class DashboardController {

    private final MenteeProfileService menteeProfileService;
    private final MentorProfileService mentorProfileService;
    private final RecommendationService recommendationService;
    private final ConnectionService connectionService;

    public DashboardController(MenteeProfileService menteeProfileService,
                               MentorProfileService mentorProfileService,
                               RecommendationService recommendationService,
                               ConnectionService connectionService) {
        this.connectionService = connectionService;
        this.menteeProfileService = menteeProfileService;
        this.mentorProfileService = mentorProfileService;
        this.recommendationService = recommendationService;
    }

    @GetMapping("/mentee/dashboard")
    public String menteeDashboard(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("profile", menteeProfileService.findOwn(user.getId()).orElse(null));
        model.addAttribute("recommendations", recommendationService.recommendFor(user.getId(), 3));
        return "mentee/dashboard";
    }

    @GetMapping("/mentor/dashboard")
    public String mentorDashboard(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("profile", mentorProfileService.findOwn(user.getId()).orElse(null));
        model.addAttribute("pendingRequests", connectionService.pendingCount(user.getId()));
        return "mentor/dashboard";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard() {
        return "admin/dashboard";
    }
}
