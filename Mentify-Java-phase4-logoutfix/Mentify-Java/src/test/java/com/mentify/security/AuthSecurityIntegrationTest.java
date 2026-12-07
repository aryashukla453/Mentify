package com.mentify.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.mentify.entity.Role;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.repository.RoleRepository;
import com.mentify.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end security behaviour through the real filter chain, MockMvc, and H2:
 * registration, BCrypt storage, cookie flags, role-based URL access, logout, bad/expired tokens, disabled users.
 * (JSP pages themselves are not rendered by MockMvc; only the chosen view / forward is checked.)
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityIntegrationTest {

    private static final String COOKIE = "mentify_token";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Value("${mentify.jwt.secret}") private String secret;

    @AfterEach
    void cleanUsers() {
        userRepository.deleteAll();
    }

    // ---------- helpers ----------

    private void createUser(String email, String password, RoleName roleName, boolean enabled) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = new User(email, passwordEncoder.encode(password), "Test " + roleName, role);
        user.setEnabled(enabled);
        userRepository.save(user);
    }

    private static String loginJson(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private MvcResult apiLogin(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(email, password))).andReturn();
    }

    private static String setCookieHeader(MvcResult result) {
        return result.getResponse().getHeaders("Set-Cookie").stream()
                .filter(h -> h.startsWith(COOKIE + "=")).findFirst().orElse(null);
    }

    private static String tokenOf(String setCookie) {
        int end = setCookie.indexOf(';');
        return setCookie.substring((COOKIE + "=").length(), end < 0 ? setCookie.length() : end);
    }

    private Cookie loginCookie(String email, String password, RoleName role) throws Exception {
        createUser(email, password, role, true);
        MvcResult result = apiLogin(email, password);
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        return new Cookie(COOKIE, tokenOf(setCookieHeader(result)));
    }

    // ---------- registration ----------

    @Test
    void registrationStoresBcryptHash() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Arya Shukla\",\"email\":\"arya@example.com\",\"password\":\"Secret123\",\"role\":\"MENTEE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("ROLE_MENTEE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        User stored = userRepository.findByEmail("arya@example.com").orElseThrow();
        assertThat(stored.getPasswordHash()).startsWith("$2").isNotEqualTo("Secret123");
        assertThat(passwordEncoder.matches("Secret123", stored.getPasswordHash())).isTrue();
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        createUser("dup@example.com", "Secret123", RoleName.ROLE_MENTEE, true);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Someone\",\"email\":\"DUP@example.com\",\"password\":\"Secret123\",\"role\":\"MENTOR\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void adminRoleEscalationViaRegistrationIsRejectedAndNoUserCreated() throws Exception {
        for (String role : new String[] {"ADMIN", "ROLE_ADMIN"}) {
            mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"fullName\":\"Evil User\",\"email\":\"evil@example.com\",\"password\":\"Secret123\",\"role\":\"" + role + "\"}"))
                    .andExpect(status().isBadRequest());
        }
        assertThat(userRepository.existsByEmail("evil@example.com")).isFalse();
    }

    @Test
    void weakPasswordIsRejectedWithFieldError() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Arya\",\"email\":\"weak@example.com\",\"password\":\"password\",\"role\":\"MENTEE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void pageRegistrationWithAdminRoleDoesNotCreateAccount() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Evil User").param("email", "evil2@example.com")
                        .param("password", "Secret123").param("confirmPassword", "Secret123").param("role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(view().name("public/register"));
        assertThat(userRepository.existsByEmail("evil2@example.com")).isFalse();
    }

    @Test
    void pageRegistrationSucceedsAndRedirectsToLogin() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "New Mentor").param("email", "mentor1@example.com")
                        .param("password", "Secret123").param("confirmPassword", "Secret123").param("role", "MENTOR"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        assertThat(userRepository.findByEmail("mentor1@example.com").orElseThrow().getRole().getName())
                .isEqualTo(RoleName.ROLE_MENTOR);
    }

    @Test
    void pagePostWithoutCsrfTokenIsForbidden() throws Exception {
        mockMvc.perform(post("/register")
                        .param("fullName", "No Csrf").param("email", "nocsrf@example.com")
                        .param("password", "Secret123").param("confirmPassword", "Secret123").param("role", "MENTEE"))
                .andExpect(status().isForbidden());
        assertThat(userRepository.existsByEmail("nocsrf@example.com")).isFalse();
    }

    // ---------- login and cookie ----------

    @Test
    void loginSetsHttpOnlySameSiteLaxCookie() throws Exception {
        createUser("login@example.com", "Secret123", RoleName.ROLE_MENTEE, true);
        MvcResult result = apiLogin("login@example.com", "Secret123");
        String header = setCookieHeader(result);
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(header).contains("HttpOnly").contains("SameSite=Lax").contains("Path=/");
        assertThat(header).doesNotContain("Secret123");
    }

    @Test
    void wrongPasswordReturns401WithoutCookie() throws Exception {
        createUser("wrong@example.com", "Secret123", RoleName.ROLE_MENTEE, true);
        MvcResult result = apiLogin("wrong@example.com", "Nope12345");
        assertThat(result.getResponse().getStatus()).isEqualTo(401);
        assertThat(setCookieHeader(result)).isNull();
    }

    @Test
    void pageLoginRedirectsToRoleDashboard() throws Exception {
        createUser("mentor@example.com", "Secret123", RoleName.ROLE_MENTOR, true);
        MvcResult result = mockMvc.perform(post("/login").with(csrf())
                        .param("email", "mentor@example.com").param("password", "Secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mentor/dashboard"))
                .andReturn();
        assertThat(setCookieHeader(result)).contains("HttpOnly");
    }

    // ---------- protected URLs ----------

    @Test
    void anonymousApiRequestGets401Json() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void anonymousPageRequestRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/mentee/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void publicPagesAreOpen() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("public/login"));
        mockMvc.perform(get("/register")).andExpect(status().isOk()).andExpect(view().name("public/register"));
    }

    @Test
    void menteeReachesOwnDashboardButNotMentorOrAdmin() throws Exception {
        Cookie cookie = loginCookie("mentee@example.com", "Secret123", RoleName.ROLE_MENTEE);
        mockMvc.perform(get("/mentee/dashboard").cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("mentee/dashboard"));
        mockMvc.perform(get("/mentor/dashboard").cookie(cookie)).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/dashboard").cookie(cookie)).andExpect(status().isForbidden());
    }

    @Test
    void mentorReachesOwnDashboardButNotMenteeOrAdmin() throws Exception {
        Cookie cookie = loginCookie("mentor2@example.com", "Secret123", RoleName.ROLE_MENTOR);
        mockMvc.perform(get("/mentor/dashboard").cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("mentor/dashboard"));
        mockMvc.perform(get("/mentee/dashboard").cookie(cookie)).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/dashboard").cookie(cookie)).andExpect(status().isForbidden());
    }

    @Test
    void adminReachesAdminDashboardOnly() throws Exception {
        Cookie cookie = loginCookie("admin@example.com", "Secret123", RoleName.ROLE_ADMIN);
        mockMvc.perform(get("/admin/dashboard").cookie(cookie))
                .andExpect(status().isOk()).andExpect(view().name("admin/dashboard"));
        mockMvc.perform(get("/mentee/dashboard").cookie(cookie)).andExpect(status().isForbidden());
    }

    @Test
    void wrongRoleOnApiPathGetsJson403() throws Exception {
        Cookie cookie = loginCookie("mentee3@example.com", "Secret123", RoleName.ROLE_MENTEE);
        mockMvc.perform(get("/api/admin/anything").cookie(cookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void dashboardRedirectPicksTheRoleDashboard() throws Exception {
        Cookie cookie = loginCookie("mentee4@example.com", "Secret123", RoleName.ROLE_MENTEE);
        mockMvc.perform(get("/dashboard").cookie(cookie))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mentee/dashboard"));
    }

    // ---------- logout ----------

    @Test
    void logoutClearsTheCookie() throws Exception {
        Cookie cookie = loginCookie("out@example.com", "Secret123", RoleName.ROLE_MENTEE);
        MvcResult result = mockMvc.perform(post("/logout").with(csrf()).cookie(cookie))
                .andExpect(status().is3xxRedirection()).andReturn();
        String header = setCookieHeader(result);
        assertThat(header).contains("Max-Age=0").contains("HttpOnly");
        assertThat(tokenOf(header)).isEmpty();
    }

    @Test
    void apiLogoutClearsTheCookie() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent()).andReturn();
        assertThat(setCookieHeader(result)).contains("Max-Age=0");
    }

    @Test
    void apiLogoutWithValidSessionClearsTheCookieWithSecureFlags() throws Exception {
        Cookie cookie = loginCookie("apiout@example.com", "Secret123", RoleName.ROLE_MENTEE);
        mockMvc.perform(get("/api/auth/me").cookie(cookie)).andExpect(status().isOk());

        MvcResult result = mockMvc.perform(post("/api/auth/logout").cookie(cookie))
                .andExpect(status().isNoContent()).andReturn();
        String header = setCookieHeader(result);
        assertThat(header).contains("Max-Age=0").contains("HttpOnly").contains("SameSite=Lax").contains("Path=/");
        assertThat(tokenOf(header)).isEmpty();

        // the browser now sends the cleared (empty) cookie: the user is anonymous again
        mockMvc.perform(get("/api/auth/me").cookie(new Cookie(COOKIE, tokenOf(header))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiLogoutWorksEvenWhenTheTokenIsInvalidOrExpired() throws Exception {
        createUser("stale@example.com", "Secret123", RoleName.ROLE_MENTEE, true);
        Clock past = Clock.fixed(Instant.now().minusSeconds(7200), ZoneId.of("Asia/Kolkata"));
        String expired = new JwtService(secret, 60, past)
                .generateToken(AuthenticatedUser.from(userRepository.findByEmail("stale@example.com").orElseThrow()));

        for (String token : new String[] {expired, "garbage-token"}) {
            MvcResult result = mockMvc.perform(post("/api/auth/logout").cookie(new Cookie(COOKIE, token)))
                    .andExpect(status().isNoContent()).andReturn();
            assertThat(setCookieHeader(result)).contains("Max-Age=0");
        }
    }

    @Test
    void openingLogoutDidNotOpenOtherMethodsOrPaths() throws Exception {
        // only POST /api/auth/logout is public; GET on the same path and other /api/auth paths still need a login
        mockMvc.perform(get("/api/auth/logout")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void pageLogoutWithExpiredTokenStillClearsTheCookieAndRedirects() throws Exception {
        createUser("stale2@example.com", "Secret123", RoleName.ROLE_MENTEE, true);
        Clock past = Clock.fixed(Instant.now().minusSeconds(7200), ZoneId.of("Asia/Kolkata"));
        String expired = new JwtService(secret, 60, past)
                .generateToken(AuthenticatedUser.from(userRepository.findByEmail("stale2@example.com").orElseThrow()));

        MvcResult result = mockMvc.perform(post("/logout").with(csrf()).cookie(new Cookie(COOKIE, expired)))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login")).andReturn();
        assertThat(setCookieHeader(result)).contains("Max-Age=0").contains("HttpOnly");
    }

    @Test
    void pageLogoutStillRequiresACsrfToken() throws Exception {
        // permitting /logout for everyone must not remove CSRF protection
        mockMvc.perform(post("/logout")).andExpect(status().isForbidden());
        Cookie cookie = loginCookie("csrfout@example.com", "Secret123", RoleName.ROLE_MENTEE);
        mockMvc.perform(post("/logout").cookie(cookie)).andExpect(status().isForbidden());
    }

    // ---------- bad tokens ----------

    @Test
    void tamperedTokenIsTreatedAsAnonymous() throws Exception {
        Cookie cookie = loginCookie("t@example.com", "Secret123", RoleName.ROLE_MENTEE);
        String v = cookie.getValue();
        String tampered = v.substring(0, v.length() - 3) + (v.endsWith("AAA") ? "BBB" : "AAA");
        mockMvc.perform(get("/api/auth/me").cookie(new Cookie(COOKIE, tampered)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenIsTreatedAsAnonymous() throws Exception {
        createUser("old@example.com", "Secret123", RoleName.ROLE_MENTEE, true);
        Clock past = Clock.fixed(Instant.now().minusSeconds(7200), ZoneId.of("Asia/Kolkata"));
        JwtService oldIssuer = new JwtService(secret, 60, past); // issued 2 h ago, valid for 1 h
        AuthenticatedUser principal = AuthenticatedUser.from(userRepository.findByEmail("old@example.com").orElseThrow());
        String expired = oldIssuer.generateToken(principal);
        mockMvc.perform(get("/api/auth/me").cookie(new Cookie(COOKIE, expired)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenOfDeletedUserIsRejected() throws Exception {
        Cookie cookie = loginCookie("gone@example.com", "Secret123", RoleName.ROLE_MENTEE);
        userRepository.deleteAll();
        mockMvc.perform(get("/api/auth/me").cookie(cookie)).andExpect(status().isUnauthorized());
    }

    // ---------- disabled user ----------

    @Test
    void disabledUserCannotLogIn() throws Exception {
        createUser("disabled@example.com", "Secret123", RoleName.ROLE_MENTEE, false);
        MvcResult result = apiLogin("disabled@example.com", "Secret123");
        assertThat(result.getResponse().getStatus()).isEqualTo(403);
        assertThat(setCookieHeader(result)).isNull();
    }

    @Test
    void userDisabledAfterLoginLosesAccessImmediately() throws Exception {
        Cookie cookie = loginCookie("later@example.com", "Secret123", RoleName.ROLE_MENTEE);
        mockMvc.perform(get("/api/auth/me").cookie(cookie)).andExpect(status().isOk());
        User user = userRepository.findByEmail("later@example.com").orElseThrow();
        user.setEnabled(false);
        userRepository.save(user);
        mockMvc.perform(get("/api/auth/me").cookie(cookie)).andExpect(status().isUnauthorized());
    }
}
