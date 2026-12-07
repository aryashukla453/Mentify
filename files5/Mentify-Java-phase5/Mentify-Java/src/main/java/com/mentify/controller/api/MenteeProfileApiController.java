package com.mentify.controller.api;

import com.mentify.dto.MenteeProfileForm;
import com.mentify.dto.MenteeProfileView;
import com.mentify.exception.ResourceNotFoundException;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.MenteeProfileService;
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
@RequestMapping("/api/mentee/profile")
@Tag(name = "Mentee profile", description = "The logged-in mentee's own profile (ROLE_MENTEE)")
public class MenteeProfileApiController {

    private final MenteeProfileService profileService;

    public MenteeProfileApiController(MenteeProfileService profileService) {
        this.profileService = profileService;
    }

    @Operation(summary = "Get my mentee profile (404 if not created yet)")
    @GetMapping
    public MenteeProfileView get(@AuthenticationPrincipal AuthenticatedUser user) {
        return profileService.findOwn(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Mentee profile not created yet"));
    }

    @Operation(summary = "Create or update my mentee profile")
    @PutMapping
    public MenteeProfileView save(@AuthenticationPrincipal AuthenticatedUser user,
                                  @Valid @RequestBody MenteeProfileForm form) {
        return profileService.saveOwn(user.getId(), form);
    }
}
