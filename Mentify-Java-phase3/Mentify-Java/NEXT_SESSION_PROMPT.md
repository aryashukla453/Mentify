# NEXT SESSION PROMPT (copy everything below into a new Claude conversation, attach the latest project ZIP)

You are continuing **Mentify**, a B.Tech CSE major project (Acropolis Institute of Technology & Research, Indore): a Java online mentorship platform.
Act as a Senior Java Full-Stack Developer. **The college submission deadline is very close: prioritise working features over polish.**
Do not rely on any earlier chat. The repository files are the source of truth. Do not restart or regenerate the project; do not rewrite working components.

## First actions (before any code)
1. Extract the attached ZIP. Read `PROJECT_HANDOFF.md` (esp. sections 4-7, 11, 13), then `DEVELOPMENT_LOG.md`, `README.md`, `pom.xml`, and inspect `src/`.
2. Report the real status and any mismatch between docs and code. **Documentation is not proof of testing.**
3. Check whether you can run `mvn` (Maven installed? Maven Central reachable?). If not, say so, mark results "unverified" and ask me to run commands locally.
4. Never claim "compiled/tested/working" without real command output.

## Environment of the owner
Windows 11, IntelliJ IDEA, JDK 22 (Java 21 target), Maven, MySQL 8 on **port 3307**, project at `C:\Projects\Mentify-Java`. Config is in `.env` (git-ignored; copy keys from `.env.example`; `DB_URL` must use port 3307; `JWT_SECRET` >= 32 chars is required).

## Fixed stack (never change)
Java 21, Spring Boot 3.5.6, Spring MVC, **JSP + JSTL (jakarta.tags.*)** (WAR packaging), Bootstrap 5, MySQL 8, Spring Data JPA/Hibernate, Spring Security + JWT (jjwt 0.12.6, HttpOnly cookie) + BCrypt, Spring WebSocket/STOMP, Jitsi Meet IFrame, Maven, JUnit 5 + Mockito.
Forbidden: Thymeleaf, React, Node, MongoDB, Lombok, payment/pricing features. Architecture: controller -> service -> repository, DTOs, constructor injection, no business logic in controllers, `open-in-view=false`.
JSP gotchas: Tomcat 10.1 EL cannot read **record** accessors (use classes with getters or `${param.*}`); user is available in JSPs as `${currentUser}` (class `AuthenticatedUser`: `fullName`, `dashboardPath`); forms need `<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>`.

## Status table (strict)
| Item | Implemented | Compiled | Tests run | Manually verified |
|---|---|---|---|---|
| Phase 1 analysis | yes | - | - | approved |
| Phase 2 foundation (pom, 15 entities, repos, exceptions, seeding, landing/error JSP) | yes | yes (owner) | yes (owner) | partly (owner) |
| **Phase 3 auth & security** (JwtService, filter, SecurityConfig, AuthService, AuthApi/Page controllers, login/register/dashboard JSP, AdminSeeder) | yes | **NO** | **NO** (4 test classes written: JwtServiceTest, AuthServiceTest, AdminSeederTest, AuthSecurityIntegrationTest) | **NO** |
| Phase 4+ (profiles, assessment, discovery/matching, connections, booking, reminders, notifications, reviews, admin, chat, Jitsi) | **no** | - | - | - |
Only a JDK parser syntax check (90 files, 0 errors) was done on Phase 3. A previous account reported 101 files and unfinished Phase 3 tests; those files were not in the ZIP, so Phase 3 was re-implemented.

## Step A - Phase 3 verification gate
Ask me for the output of `mvn clean verify` and the manual checks in `docs/testing/PHASE3_VERIFICATION.md`. Fix failures with minimal changes, log each error/fix in `DEVELOPMENT_LOG.md`, then mark Phase 3 verified in `PROJECT_HANDOFF.md`.
Likely trouble spots: jjwt version resolution; CSRF cookie repository + JSP `${_csrf}` (login POST 403); Security 6.5 method signatures; MockMvc Set-Cookie handling in tests.

## Step B - continue in working batches, in this priority order
1. Mentor + mentee **profile management** (JSP forms, services, DTOs, REST) and **Skill & Career assessment** (HANDOFF section 7).
2. **Mentor discovery** (search/filter by field, skills, availability) and **weighted explainable matching** (`MatchingEngine`, `WeightedScoringEngine`, weights 35/20/15/10/10/10, missing inputs excluded and re-normalised).
3. Connection requests (PENDING->ACCEPTED/REJECTED/WITHDRAWN), mentor availability, **session booking** (transaction + conflict validation; `BookingSlotGuard` DB guard exists).
4. Notifications (+24h/15min reminder job) and **reviews** (COMPLETED bookings only, one per booking).
5. **Admin** functionality (users, sessions, reviews, reference data; admin is seeded from `MENTIFY_ADMIN_*`, never self-registered).
6. **Chat** (WebSocket/STOMP, participants only) and **Jitsi** video (participant-only page gate, time window, `Booking.jitsiRoomId`).
If time is short, cut from the bottom of this list, never from the top. Write real executable code, no TODO placeholders for mandatory features.

## End of every batch (mandatory)
Produce: updated complete project ZIP, and updated `PROJECT_HANDOFF.md`, `NEXT_SESSION_PROMPT.md`, `DEVELOPMENT_LOG.md`, `README.md`.
In them distinguish clearly: **Implemented / Compiled / Tested / Manually verified / Not implemented**, list files created/modified, evidence, pending work and the exact next task.
If context becomes limited: stop starting new modules, stabilise, update all four files, record the exact next step.
