package com.mentify.controller.page;

import com.mentify.dto.ConnectionRequestForm;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.ConnectionService;
import com.mentify.util.FlashActions;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Mentorship requests (mentee side and mentor side). The acting user always comes from the login;
 * URLs only name the target (mentor profile / connection), and the service verifies ownership.
 */
@Controller
public class ConnectionPageController {

    private final ConnectionService connectionService;

    public ConnectionPageController(ConnectionService connectionService) {
        this.connectionService = connectionService;
    }

    @PostMapping("/mentee/mentors/{profileId}/request")
    public String request(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long profileId,
                          @ModelAttribute ConnectionRequestForm form, RedirectAttributes redirect) {
        String message = form.getIntroMessage();
        if (message != null && message.length() > 500) {
            redirect.addFlashAttribute("errorMessage", "The message must be at most 500 characters");
            return "redirect:/mentee/mentors/" + profileId;
        }
        return FlashActions.run(redirect, () -> connectionService.request(user.getId(), profileId, message),
                "Your mentorship request has been sent.", "/mentee/mentors/" + profileId);
    }

    @GetMapping("/mentee/connections")
    public String myRequests(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("connections", connectionService.outgoing(user.getId()));
        return "mentee/connections";
    }

    @PostMapping("/mentee/connections/{id}/withdraw")
    public String withdraw(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                           RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> connectionService.withdraw(user.getId(), id),
                "Your request has been withdrawn.", "/mentee/connections");
    }

    @GetMapping("/mentor/requests")
    public String incoming(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("connections", connectionService.incoming(user.getId()));
        return "mentor/requests";
    }

    @PostMapping("/mentor/requests/{id}/accept")
    public String accept(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                         RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> connectionService.accept(user.getId(), id),
                "Request accepted. The mentee can now book sessions with you.", "/mentor/requests");
    }

    @PostMapping("/mentor/requests/{id}/reject")
    public String reject(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                         RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> connectionService.reject(user.getId(), id),
                "Request rejected.", "/mentor/requests");
    }
}
