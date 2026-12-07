package com.mentify.controller.api;

import com.mentify.dto.LoginRequest;
import com.mentify.dto.RegisterRequest;
import com.mentify.dto.UserSummary;
import com.mentify.security.AuthCookieManager;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Register, log in (JWT in an HttpOnly cookie), log out, current user")
public class AuthApiController {

    private final AuthService authService;
    private final AuthCookieManager cookieManager;

    public AuthApiController(AuthService authService, AuthCookieManager cookieManager) {
        this.authService = authService;
        this.cookieManager = cookieManager;
    }

    @Operation(summary = "Register a MENTEE or MENTOR account (ADMIN cannot be registered)")
    @PostMapping("/register")
    public ResponseEntity<UserSummary> register(@Valid @RequestBody RegisterRequest request) {
        AuthenticatedUser user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserSummary.from(user));
    }

    @Operation(summary = "Log in; sets the authentication cookie")
    @PostMapping("/login")
    public UserSummary login(@Valid @RequestBody LoginRequest request,
                             HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        AuthService.LoginResult result = authService.login(request);
        cookieManager.write(httpRequest, httpResponse, result.token());
        return UserSummary.from(result.user());
    }

    @Operation(summary = "Log out; clears the authentication cookie")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        cookieManager.clear(httpRequest, httpResponse);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Currently logged-in user")
    @GetMapping("/me")
    public UserSummary me(@AuthenticationPrincipal AuthenticatedUser user) {
        return UserSummary.from(user);
    }
}
