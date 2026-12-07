package com.mentify.controller.page;

import com.mentify.dto.MentorProfileForm;
import com.mentify.dto.MentorProfileView;
import com.mentify.exception.MentifyException;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.MentorProfileService;
import com.mentify.service.ReferenceDataService;
import com.mentify.util.FormErrors;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Mentor profile pages. The profile is always the logged-in mentor's own (id taken from the security
 * context), and /mentor/** is restricted to ROLE_MENTOR by SecurityConfig.
 */
@Controller
@RequestMapping("/mentor/profile")
public class MentorProfilePageController {

    private final MentorProfileService profileService;
    private final ReferenceDataService referenceData;

    public MentorProfilePageController(MentorProfileService profileService, ReferenceDataService referenceData) {
        this.profileService = profileService;
        this.referenceData = referenceData;
    }

    @GetMapping
    public String view(@AuthenticationPrincipal AuthenticatedUser user, Model model, RedirectAttributes redirect) {
        Optional<MentorProfileView> profile = profileService.findOwn(user.getId());
        if (profile.isEmpty()) {
            redirect.addFlashAttribute("infoMessage", "Create your mentor profile so mentees can find you.");
            return "redirect:/mentor/profile/edit";
        }
        model.addAttribute("profile", profile.get());
        return "mentor/profile";
    }

    @GetMapping("/edit")
    public String editForm(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("form", profileService.formFor(user.getId()));
        model.addAttribute("isNew", profileService.findOwn(user.getId()).isEmpty());
        addReferenceData(model);
        return "mentor/profile-edit";
    }

    @PostMapping("/edit")
    public String save(@AuthenticationPrincipal AuthenticatedUser user,
                       @Valid @ModelAttribute("form") MentorProfileForm form, BindingResult binding,
                       Model model, RedirectAttributes redirect) {
        Map<String, String> errors = FormErrors.from(binding);
        if (errors.isEmpty()) {
            try {
                profileService.saveOwn(user.getId(), form);
                redirect.addFlashAttribute("successMessage", "Your profile has been saved.");
                return "redirect:/mentor/profile";
            } catch (MentifyException ex) {
                errors.put("form", ex.getMessage());
            }
        }
        model.addAttribute("errors", errors);
        model.addAttribute("isNew", profileService.findOwn(user.getId()).isEmpty());
        addReferenceData(model);
        return "mentor/profile-edit";
    }

    private void addReferenceData(Model model) {
        model.addAttribute("departments", referenceData.departments());
        model.addAttribute("categories", referenceData.categories());
        model.addAttribute("allSkills", referenceData.skills());
    }
}
