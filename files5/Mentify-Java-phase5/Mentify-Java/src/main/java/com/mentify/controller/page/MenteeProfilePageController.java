package com.mentify.controller.page;

import com.mentify.dto.MenteeProfileForm;
import com.mentify.dto.MenteeProfileView;
import com.mentify.entity.enums.EducationLevel;
import com.mentify.exception.MentifyException;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.MenteeProfileService;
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

/** Mentee profile pages (own profile only; /mentee/** is restricted to ROLE_MENTEE). */
@Controller
@RequestMapping("/mentee/profile")
public class MenteeProfilePageController {

    private final MenteeProfileService profileService;
    private final ReferenceDataService referenceData;

    public MenteeProfilePageController(MenteeProfileService profileService, ReferenceDataService referenceData) {
        this.profileService = profileService;
        this.referenceData = referenceData;
    }

    @GetMapping
    public String view(@AuthenticationPrincipal AuthenticatedUser user, Model model, RedirectAttributes redirect) {
        Optional<MenteeProfileView> profile = profileService.findOwn(user.getId());
        if (profile.isEmpty()) {
            redirect.addFlashAttribute("infoMessage", "Create your profile to get mentor recommendations.");
            return "redirect:/mentee/profile/edit";
        }
        model.addAttribute("profile", profile.get());
        return "mentee/profile";
    }

    @GetMapping("/edit")
    public String editForm(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("form", profileService.formFor(user.getId()));
        model.addAttribute("isNew", profileService.findOwn(user.getId()).isEmpty());
        addReferenceData(model);
        return "mentee/profile-edit";
    }

    @PostMapping("/edit")
    public String save(@AuthenticationPrincipal AuthenticatedUser user,
                       @Valid @ModelAttribute("form") MenteeProfileForm form, BindingResult binding,
                       Model model, RedirectAttributes redirect) {
        Map<String, String> errors = FormErrors.from(binding);
        if (errors.isEmpty()) {
            try {
                profileService.saveOwn(user.getId(), form);
                redirect.addFlashAttribute("successMessage", "Your profile has been saved.");
                return "redirect:/mentee/profile";
            } catch (MentifyException ex) {
                errors.put("form", ex.getMessage());
            }
        }
        model.addAttribute("errors", errors);
        model.addAttribute("isNew", profileService.findOwn(user.getId()).isEmpty());
        addReferenceData(model);
        return "mentee/profile-edit";
    }

    private void addReferenceData(Model model) {
        model.addAttribute("departments", referenceData.departments());
        model.addAttribute("categories", referenceData.categories());
        model.addAttribute("allSkills", referenceData.skills());
        model.addAttribute("educationLevels", EducationLevel.values());
    }
}
