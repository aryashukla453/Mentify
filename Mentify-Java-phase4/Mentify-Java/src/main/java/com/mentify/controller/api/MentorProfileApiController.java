package com.mentify.controller.api;

import com.mentify.dto.MentorProfileForm;
import com.mentify.dto.MentorProfileView;
import com.mentify.exception.ResourceNotFoundException;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.MentorProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mentor/profile")
@Tag(name = "Mentor profile", description = "The logged-in mentor's own profile (ROLE_MENTOR)")
public class MentorProfileApiController {

    private final MentorProfileService profileService;

    public MentorProfileApiController(MentorProfileService profileService) {
        this.profileService = profileService;
    }

    @Operation(summary = "Get my mentor profile (404 if not created yet)")
    @GetMapping
    public MentorProfileView get(@AuthenticationPrincipal AuthenticatedUser user) {
        return profileService.findOwn(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Mentor profile not created yet"));
    }

    @Operation(summary = "Create or update my mentor profile")
    @PutMapping
    public MentorProfileView save(@AuthenticationPrincipal AuthenticatedUser user,
                                  @Valid @RequestBody MentorProfileForm form) {
        return profileService.saveOwn(user.getId(), form);
    }
}
