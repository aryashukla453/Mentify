package com.mentify.controller.page;

import com.mentify.dto.BookingRequestForm;
import com.mentify.exception.MentifyException;
import com.mentify.scheduling.BookingPolicy;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.AvailabilityService;
import com.mentify.service.BookingService;
import com.mentify.service.ConnectionService;
import com.mentify.service.MentorDiscoveryService;
import com.mentify.util.FlashActions;
import com.mentify.util.FormErrors;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Session booking pages for mentees and the booking inbox / actions for mentors. Ownership is enforced in BookingService. */
@Controller
public class BookingPageController {

    private final BookingService bookingService;
    private final AvailabilityService availabilityService;
    private final ConnectionService connectionService;
    private final MentorDiscoveryService discoveryService;
    private final BookingPolicy policy;

    public BookingPageController(BookingService bookingService, AvailabilityService availabilityService,
                                 ConnectionService connectionService, MentorDiscoveryService discoveryService,
                                 BookingPolicy policy) {
        this.bookingService = bookingService;
        this.availabilityService = availabilityService;
        this.connectionService = connectionService;
        this.discoveryService = discoveryService;
        this.policy = policy;
    }

    // ---------- mentee ----------

    @GetMapping("/mentee/mentors/{profileId}/book")
    public String bookingForm(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long profileId,
                              Model model, RedirectAttributes redirect) {
        if (!isConnected(user, profileId)) {
            redirect.addFlashAttribute("errorMessage",
                    "You can book sessions once this mentor has accepted your request.");
            return "redirect:/mentee/mentors/" + profileId;
        }
        model.addAttribute("form", new BookingRequestForm());
        return render(profileId, model);
    }

    @PostMapping("/mentee/mentors/{profileId}/book")
    public String book(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long profileId,
                       @Valid @ModelAttribute("form") BookingRequestForm form, BindingResult binding,
                       Model model, RedirectAttributes redirect) {
        Map<String, String> errors = FormErrors.from(binding);
        if (errors.isEmpty()) {
            try {
                bookingService.request(user.getId(), profileId, form);
                redirect.addFlashAttribute("successMessage",
                        "Session requested. The mentor has to confirm it; you can follow the status here.");
                return "redirect:/mentee/bookings";
            } catch (MentifyException ex) {
                errors.put("form", ex.getMessage());
            }
        }
        model.addAttribute("errors", errors);
        return render(profileId, model);
    }

    @GetMapping("/mentee/bookings")
    public String menteeBookings(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("bookings", bookingService.forMentee(user.getId()));
        return "mentee/bookings";
    }

    @PostMapping("/mentee/bookings/{id}/cancel")
    public String menteeCancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                               RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> bookingService.cancel(user.getId(), id),
                "Session cancelled.", "/mentee/bookings");
    }

    // ---------- mentor ----------

    @GetMapping("/mentor/bookings")
    public String mentorBookings(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("bookings", bookingService.forMentor(user.getId()));
        return "mentor/bookings";
    }

    @PostMapping("/mentor/bookings/{id}/confirm")
    public String confirm(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                          RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> bookingService.confirm(user.getId(), id),
                "Session confirmed.", "/mentor/bookings");
    }

    @PostMapping("/mentor/bookings/{id}/reject")
    public String reject(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                         RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> bookingService.reject(user.getId(), id),
                "Session request rejected.", "/mentor/bookings");
    }

    @PostMapping("/mentor/bookings/{id}/cancel")
    public String mentorCancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                               RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> bookingService.cancel(user.getId(), id),
                "Session cancelled.", "/mentor/bookings");
    }

    @PostMapping("/mentor/bookings/{id}/complete")
    public String complete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                           RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> bookingService.complete(user.getId(), id),
                "Session marked as completed.", "/mentor/bookings");
    }

    private boolean isConnected(AuthenticatedUser user, Long profileId) {
        return connectionService.between(user.getId(), profileId).map(c -> c.isCanBook()).orElse(false);
    }

    private String render(Long profileId, Model model) {
        model.addAttribute("mentor", discoveryService.getMentor(profileId));
        model.addAttribute("days", availabilityService.slotsFor(profileId));
        model.addAttribute("durations", policy.allowedDurations());
        return "mentee/book";
    }
}
