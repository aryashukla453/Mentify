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
| Phase 2 foundation | yes | yes (owner) | yes (owner) | partly (owner) |
| Phase 3 auth & security (+ logout fix) | yes | yes (owner) | yes (inside the owner's 121-test BUILD SUCCESS) | not reported |
| Phase 4 profiles, discovery, matching | yes | yes (owner) | yes (owner reports 121 tests, 0 failures) | app started (owner); **browser + database walkthrough NOT fully completed** |
| **Phase 5 connections, availability, session booking** (services, 3 page + 3 REST controllers, 7 JSPs, 57 tests) | yes | **NO** | **NO** | **NO** (SQL/guard/race checked on real MySQL 8.0.46 with hand-written tables only) |
| Notifications/reminders, reviews, admin, chat, Jitsi, assessment | **no** | - | - | - |
Owner-reported results were never seen as logs by the assistant. The assistant's sandbox has no Maven access; its evidence for Phase 5 is: parser check (159 files), javac compile + harness of the pure `scheduling` package, MySQL 8 checks (`docs/database/mysql8-check/`).
Key Phase 5 design facts: no schema change; booking = mentor-row lock + READ_COMMITTED transaction + overlap queries + `BookingSlotGuard` (MySQL-only, disabled in H2 tests); actor ids come from the security context only; time = `Clock` (Asia/Kolkata); JSPs use preformatted strings from `SchedulingMapper`.
Expected next build result: 178 tests (121 + 57).

## Step A - verification gate (runbooks: `docs/testing/PHASE4_VERIFICATION.md` top section, `docs/testing/PHASE5_VERIFICATION.md`; helper `scripts/verify-phase4.ps1`)
Ask the owner for the `mvn clean verify` summary, `SHOW CREATE TABLE bookings` (guard present?) and the walkthrough results. Fix failures minimally, log each in `DEVELOPMENT_LOG.md`, then update the status table.
Likely trouble spots: MockMvc/JSON assertions in `SchedulingApiIntegrationTest`; form binding of `LocalTime`/`LocalDateTime`; `isolation = READ_COMMITTED` on `BookingServiceImpl.request`; JSP EL in the new pages.

## Step B - continue in working batches, in this priority order
1. **Notifications + reminders + reviews**: `Notification` rows for connection/booking events, `@Scheduled` job (24 h and 15 min before CONFIRMED sessions, flags `Booking.reminder24hSent/reminder15mSent`), notification list/bell; reviews only for COMPLETED bookings, one per booking, feeding `MentorProfile.avgRating/reviewCount`.
2. **Admin** functionality (users, sessions, reviews, reference data; admin seeded from `MENTIFY_ADMIN_*`).
3. **Chat** (WebSocket/STOMP, participants of an ACCEPTED connection only) and **Jitsi** video (`Booking.jitsiRoomId` exists; page `/sessions/{id}/video` with participant-only gate and time window).
4. Skill & career assessment and the 6-criterion matching extension (HANDOFF section 7).
If time is short, cut from the bottom of this list, never from the top. Write real executable code, no TODO placeholders for mandatory features.

## End of every batch (mandatory)
Produce: updated complete project ZIP, and updated `PROJECT_HANDOFF.md`, `NEXT_SESSION_PROMPT.md`, `DEVELOPMENT_LOG.md`, `README.md`.
In them distinguish clearly: **Implemented / Compiled / Tested / Manually verified / Not implemented**, list files created/modified, evidence, pending work and the exact next task.
If context becomes limited: stop starting new modules, stabilise, update all four files, record the exact next step.
