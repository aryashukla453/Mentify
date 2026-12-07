package com.mentify.controller.page;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Role dashboards. Access is enforced by SecurityConfig URL rules (/mentee/**, /mentor/**, /admin/**). */
@Controller
public class DashboardController {

    @GetMapping("/mentee/dashboard")
    public String menteeDashboard() {
        return "mentee/dashboard";
    }

    @GetMapping("/mentor/dashboard")
    public String mentorDashboard() {
        return "mentor/dashboard";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard() {
        return "admin/dashboard";
    }
}
