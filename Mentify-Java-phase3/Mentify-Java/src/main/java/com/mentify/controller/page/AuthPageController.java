package com.mentify.controller.page;

import com.mentify.dto.LoginRequest;
import com.mentify.dto.RegisterRequest;
import com.mentify.exception.MentifyException;
import com.mentify.security.AuthCookieManager;
import com.mentify.security.AuthenticatedUser;
import com.mentify.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Login, registration, logout and the role-based redirect for the JSP front end. Business rules live in AuthService. */
@Controller
public class AuthPageController {

    private final AuthService authService;
    private final AuthCookieManager cookieManager;

    public AuthPageController(AuthService authService, AuthCookieManager cookieManager) {
        this.authService = authService;
        this.cookieManager = cookieManager;
    }

    @GetMapping("/login")
    public String loginPage(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        if (user != null) {
            return "redirect:" + user.getDashboardPath();
        }
        model.addAttribute("loginRequest", new LoginRequest("", ""));
        return "public/login";
    }

    @PostMapping("/login")
    public String login(@Valid @ModelAttribute("loginRequest") LoginRequest request, BindingResult binding,
                        HttpServletRequest httpRequest, HttpServletResponse httpResponse, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("errorMessage", "Enter your email and password");
            return "public/login";
        }
        try {
            AuthService.LoginResult result = authService.login(request);
            cookieManager.write(httpRequest, httpResponse, result.token());
            return "redirect:" + result.user().getDashboardPath();
        } catch (MentifyException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "public/login";
        }
    }

    @GetMapping("/register")
    public String registerPage(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        if (user != null) {
            return "redirect:" + user.getDashboardPath();
        }
        model.addAttribute("registerRequest", new RegisterRequest("", "", "", "MENTEE"));
        return "public/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerRequest") RegisterRequest request,
                           BindingResult binding,
                           @RequestParam(name = "confirmPassword", defaultValue = "") String confirmPassword,
                           Model model, RedirectAttributes redirect) {
        Map<String, String> errors = new LinkedHashMap<>();
        binding.getFieldErrors().forEach(f -> errors.putIfAbsent(f.getField(), f.getDefaultMessage()));
        if (!errors.containsKey("password") && request.password() != null
                && !request.password().equals(confirmPassword)) {
            errors.put("confirmPassword", "Passwords do not match");
        }
        if (!errors.isEmpty()) {
            model.addAttribute("errors", errors);
            return "public/register";
        }
        try {
            authService.register(request);
        } catch (MentifyException ex) {
            errors.put(ex.getStatus().value() == 409 ? "email" : "form", ex.getMessage());
            model.addAttribute("errors", errors);
            return "public/register";
        }
        redirect.addFlashAttribute("successMessage", "Account created. Please log in.");
        return "redirect:/login";
    }

    /** POST only and CSRF-protected, so another site cannot log a user out. */
    @PostMapping("/logout")
    public String logout(HttpServletRequest request, HttpServletResponse response, RedirectAttributes redirect) {
        cookieManager.clear(request, response);
        redirect.addFlashAttribute("infoMessage", "You have been logged out.");
        return "redirect:/login";
    }

    /** Sends the logged-in user to the dashboard of their role. */
    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AuthenticatedUser user) {
        return "redirect:" + user.getDashboardPath();
    }
}
