package com.mentify.controller.api;

import com.mentify.dto.AvailabilityForm;
import com.mentify.dto.AvailabilityView;
import com.mentify.dto.DaySlotsView;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.AvailabilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Availability", description = "Mentor weekly availability and the free slots mentees can see")
public class AvailabilityApiController {

    private final AvailabilityService availabilityService;

    public AvailabilityApiController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @Operation(summary = "Mentor: my availability windows")
    @GetMapping("/api/mentor/availability")
    public List<AvailabilityView> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return availabilityService.listOwn(user.getId());
    }

    @Operation(summary = "Mentor: add a weekly window (dayOfWeek, startTime HH:mm, endTime HH:mm, slotMinutes)")
    @PostMapping("/api/mentor/availability")
    public ResponseEntity<AvailabilityView> add(@AuthenticationPrincipal AuthenticatedUser user,
                                                @Valid @RequestBody AvailabilityForm form) {
        return ResponseEntity.status(HttpStatus.CREATED).body(availabilityService.add(user.getId(), form));
    }

    @Operation(summary = "Mentor: delete one of my windows")
    @DeleteMapping("/api/mentor/availability/{id}")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        availabilityService.remove(user.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Mentor: switch one of my windows on or off")
    @PutMapping("/api/mentor/availability/{id}/active")
    public AvailabilityView setActive(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                      @RequestParam boolean value) {
        return availabilityService.setActive(user.getId(), id, value);
    }

    @Operation(summary = "Mentee: free slots of a mentor for the next days")
    @GetMapping("/api/mentee/mentors/{profileId}/slots")
    public List<DaySlotsView> slots(@PathVariable Long profileId) {
        return availabilityService.slotsFor(profileId);
    }
}
