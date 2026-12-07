package com.mentify.controller.page;

import com.mentify.dto.AvailabilityForm;
import com.mentify.exception.MentifyException;
import com.mentify.scheduling.BookingPolicy;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.AvailabilityService;
import com.mentify.util.FlashActions;
import com.mentify.util.FormErrors;
import jakarta.validation.Valid;
import java.time.DayOfWeek;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Mentor availability management (own windows only; /mentor/** is restricted to ROLE_MENTOR). */
@Controller
@RequestMapping("/mentor/availability")
public class AvailabilityPageController {

    private final AvailabilityService availabilityService;
    private final BookingPolicy policy;

    public AvailabilityPageController(AvailabilityService availabilityService, BookingPolicy policy) {
        this.availabilityService = availabilityService;
        this.policy = policy;
    }

    @GetMapping
    public String view(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("form", new AvailabilityForm());
        return render(user, model);
    }

    @PostMapping
    public String add(@AuthenticationPrincipal AuthenticatedUser user,
                      @Valid @ModelAttribute("form") AvailabilityForm form, BindingResult binding,
                      Model model, RedirectAttributes redirect) {
        Map<String, String> errors = FormErrors.from(binding);
        if (errors.isEmpty()) {
            try {
                availabilityService.add(user.getId(), form);
                redirect.addFlashAttribute("successMessage", "Availability added.");
                return "redirect:/mentor/availability";
            } catch (MentifyException ex) {
                errors.put("form", ex.getMessage());
            }
        }
        model.addAttribute("errors", errors);
        return render(user, model);
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                         RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> availabilityService.remove(user.getId(), id),
                "Availability removed. Sessions that are already booked are not affected.", "/mentor/availability");
    }

    @PostMapping("/{id}/enable")
    public String enable(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                         RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> availabilityService.setActive(user.getId(), id, true),
                "Availability switched on.", "/mentor/availability");
    }

    @PostMapping("/{id}/disable")
    public String disable(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                          RedirectAttributes redirect) {
        return FlashActions.run(redirect, () -> availabilityService.setActive(user.getId(), id, false),
                "Availability switched off. Sessions that are already booked are not affected.", "/mentor/availability");
    }

    private String render(AuthenticatedUser user, Model model) {
        model.addAttribute("windows", availabilityService.listOwn(user.getId()));
        model.addAttribute("days", DayOfWeek.values());
        model.addAttribute("slotOptions", policy.allowedDurations());
        return "mentor/availability";
    }
}
