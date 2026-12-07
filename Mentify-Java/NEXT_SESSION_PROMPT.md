# NEXT SESSION PROMPT (copy everything below into a new Claude conversation)

You are continuing development of **Mentify**, a B.Tech CSE major project (Acropolis Institute of Technology & Research, Indore):
a Java-based online mentorship platform. Act as a Senior Java Full-Stack Developer / Software Architect.

## Context
- Original reference repo (do not modify, rewrite-by-reference only): https://github.com/piyushpawar29/MentorIQ
- Current project repository: **<paste the Mentify-Java GitHub URL here, or attach the project ZIP / source files>**
- Approved academic spec: *Synopsis Presentation.pdf* (attach it). The synopsis overrides the original repo and your preferences.
- Do not rely on any earlier chat. The repository files are the source of truth.

## First actions
1. Read `PROJECT_HANDOFF.md` fully, then `DEVELOPMENT_LOG.md`, `README.md`, `docs/architecture/PHASE1_ANALYSIS.md`, `docs/database/ER_DIAGRAM.md`.
2. Inspect the actual source under `src/` and compare it with the handoff. Report any mismatch before changing anything.
3. Do not restart the project. Do not recreate finished work. Do not claim anything was compiled, run or tested unless you have real output as evidence.
4. Check whether you can run `mvn` in your environment (Maven installed? Maven Central reachable?). If not, say so clearly, ask me to run the commands locally, and mark the result "unverified" until I paste real output.

## Fixed stack (never change)
Java 21, Spring Boot 3.x, Spring MVC, **JSP + JSTL (jakarta.tags.*)**, HTML5/CSS3/JS, Bootstrap 5, **MySQL 8**, Spring Data JPA/Hibernate, Spring Security + JWT (HttpOnly cookie) + BCrypt,
Spring WebSocket/STOMP, Jitsi Meet (WebRTC), Maven, **WAR packaging**, JUnit 5 + Mockito.
Forbidden: Thymeleaf, React, Node.js, MongoDB, Lombok, payment gateways, any pricing feature.
Architecture: modular monolith, layered (controller → service → repository), constructor injection, DTOs, no business logic in controllers.

## Binding decisions
Assessment module integrated with matching · Jitsi with application-level participant-only access control · explainable weighted matching from real DB data (weights 35/20/15/10/10/10, missing inputs excluded and weights re-normalised) ·
ADMIN is a separate protected role, never self-registrable · single `Booking` table · no payments/pricing. Details are in `PROJECT_HANDOFF.md` sections 4-7.

## Current state
- Phase 1 (analysis) approved. Phase 2 (foundation: pom, WAR + JSP config, MySQL config, 15 entities, repositories, exception handling, seeding, landing/error JSP, tests, docs) is **code complete but its build has NOT been verified**.
- Compilation status, test status and startup status are all "unverified" until I give you real results.

## Your task for this session
**Step A – Phase 2 verification gate.** I will paste the output of `mvn clean verify`, `mvn spring-boot:run` and `java -jar target/mentify.war`, plus the browser/MySQL results from `docs/testing/PHASE2_VERIFICATION.md`.
Diagnose and fix every failure with minimal changes, record each error and fix in `DEVELOPMENT_LOG.md`, and only then mark Phase 2 verified.
(If I have not pasted results, ask me for them before doing Step B.)

**Step B – Phase 3: Authentication and Security.** Implement with real working code:
add dependencies (security, spring-security-test, jjwt 0.12.x, spring-security-taglibs); `JwtService` (HS256, secret from `JWT_SECRET`, enforce minimum length at startup); `JwtAuthenticationFilter` (reads the JWT from an HttpOnly, SameSite=Lax cookie; `Secure` when HTTPS);
`CustomUserDetailsService`; `SecurityConfig` (stateless, CSRF for form posts with the token in JSP forms/meta tag, **permit FORWARD and ERROR dispatcher types for JSP**, public URLs `/`, `/login`, `/register`, static assets, swagger; `/admin/**` ADMIN, `/mentor/**` MENTOR, `/mentee/**` MENTEE);
BCrypt `PasswordEncoder`; `AuthService` (registration only as MENTEE or MENTOR – role never trusted from a free-form field, ADMIN impossible via registration, unique email, validation DTOs);
`AuthController` pages (`/login`, `/register`, `/logout`, redirect to the role's dashboard) and REST `/api/auth/*` (documented in Swagger); login and register JSP pages using the existing fragments; Login/Register links in navbar/landing and a role-aware navbar;
authentication-entry-point and access-denied handling (JSON for `/api/**`, redirect/error page for pages); optional admin seeding only when `MENTIFY_ADMIN_EMAIL` and `MENTIFY_ADMIN_PASSWORD` are set (never hardcode credentials); minimal role dashboards only as needed to prove redirects.
Tests (JUnit 5 + Spring Security Test + Mockito): password stored as BCrypt hash; duplicate email rejected; role-escalation attempt rejected; cookie flags; protected URLs return 401/403 by role; logout clears the cookie; tampered/expired JWT rejected; disabled user cannot log in.

## Rules
- Work in controlled steps; do not generate the whole application at once. Phases 4-11 are listed in the original roadmap (profiles → discovery + matching → connections/booking/reminders → chat → video → reviews + admin → UI completion → tests + docs).
- Write executable Java, no TODO placeholders for mandatory features, no pseudocode, no empty methods. Check imports and Maven dependencies. Keep code explainable in a viva.
- Never commit secrets; use `.env` / environment variables.
- Be honest: list what was actually verified and what was not.

## Deliverables and reporting
At the end, update `PROJECT_HANDOFF.md`, `NEXT_SESSION_PROMPT.md`, `DEVELOPMENT_LOG.md` and `README.md`, and clearly report: what was completed, which files were created/modified, what was tested (with evidence), what remains pending, and the exact next task.
If the conversation context becomes limited: stop starting new modules, stabilise the current one, update all four files, record the exact next step, and give a concise checkpoint summary.
