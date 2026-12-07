package com.mentify.controller.api;

import com.mentify.dto.ConnectionRequestForm;
import com.mentify.dto.ConnectionView;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.ConnectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Connections", description = "Mentorship requests: mentee requests/withdraws, mentor accepts/rejects")
public class ConnectionApiController {

    private final ConnectionService connectionService;

    public ConnectionApiController(ConnectionService connectionService) {
        this.connectionService = connectionService;
    }

    @Operation(summary = "Mentee: request mentorship from a mentor (mentor profile id in the path)")
    @PostMapping("/api/mentee/mentors/{profileId}/connection")
    public ResponseEntity<ConnectionView> request(@AuthenticationPrincipal AuthenticatedUser user,
                                                  @PathVariable Long profileId,
                                                  @Valid @RequestBody(required = false) ConnectionRequestForm form) {
        String message = form == null ? null : form.getIntroMessage();
        return ResponseEntity.status(HttpStatus.CREATED).body(connectionService.request(user.getId(), profileId, message));
    }

    @Operation(summary = "Mentee: my requests")
    @GetMapping("/api/mentee/connections")
    public List<ConnectionView> outgoing(@AuthenticationPrincipal AuthenticatedUser user) {
        return connectionService.outgoing(user.getId());
    }

    @Operation(summary = "Mentee: withdraw a pending request")
    @PostMapping("/api/mentee/connections/{id}/withdraw")
    public ConnectionView withdraw(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return connectionService.withdraw(user.getId(), id);
    }

    @Operation(summary = "Mentor: requests sent to me")
    @GetMapping("/api/mentor/connections")
    public List<ConnectionView> incoming(@AuthenticationPrincipal AuthenticatedUser user) {
        return connectionService.incoming(user.getId());
    }

    @Operation(summary = "Mentor: accept a pending request")
    @PostMapping("/api/mentor/connections/{id}/accept")
    public ConnectionView accept(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return connectionService.accept(user.getId(), id);
    }

    @Operation(summary = "Mentor: reject a pending request")
    @PostMapping("/api/mentor/connections/{id}/reject")
    public ConnectionView reject(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return connectionService.reject(user.getId(), id);
    }
}
