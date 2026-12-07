# Mentify – PROJECT HANDOFF (master technical memory)

Last updated: 2026-12-06 · Current phase: **Phase 5 (connections, availability, session booking) complete in code, build UNVERIFIED**. Phase 4: owner reports `mvn clean verify` BUILD SUCCESS with 121 tests passing and the app starting; the Phase 4 browser/database walkthrough is NOT fully completed · Next: owner verifies Phase 5 (docs/testing/PHASE5_VERIFICATION.md), then notifications/reminders + reviews.

## 1. Project identity
- **Mentify** – online mentorship platform, B.Tech CSE major project, Acropolis Institute of Technology & Research, Indore.
- Developer/user: Arya Shukla (team of 5; supervisor Prof. Kavita Namdev).
- Original reference repo (do not modify): https://github.com/piyushpawar29/MentorIQ (Next.js + Express + MongoDB). Mentify is a **rewrite guided by it**, not a port.
- Authoritative academic spec: *Synopsis Presentation.pdf* (19 slides). Where it conflicts with the original repo, the synopsis wins.
- Target repo name: `Mentify-Java` (user creates and pushes it; the assistant cannot push to GitHub).
- Note: synopsis slide 14 says "Mentora" – treated as a typo for Mentify.

## 2. Synopsis requirements (summary)
FR: registration/login + dashboards; mentor-mentee connection (request-accept); real-time chat; profile management (skills, experience, interests);
session requests based on mentor availability; search + filter (field, skills, availability).
Key features: matchmaking, chat, scheduling + automated reminders, built-in video calling, ratings and reviews.
NFR: performance, horizontal scalability, responsive UI, passwords/personal data encrypted at rest and in transit.
Architecture slide: JSP+Spring MVC → Spring Boot REST controllers → Calendar Booking / Service Layer / Matching → MySQL; includes **Mentee Assessment (Skill & Career Test)**.
UI slide: Login/Register, Mentee Dashboard (career assessment, mentor search, booking), Mentor Dashboard, Booking page, Profile page.

## 3. Final technology stack (fixed – do not change)
Java 21 · Spring Boot 3.x (pom parent **3.5.6**) · Spring MVC · JSP + JSTL (jakarta.tags.*) · HTML5/CSS3/JS · Bootstrap 5 (CDN) · MySQL 8 ·
Spring Data JPA/Hibernate · Spring Security + JWT (jjwt, Phase 3) + BCrypt · Spring WebSocket/STOMP · Jitsi Meet IFrame API (WebRTC) ·
Maven · JUnit 5 + Mockito + Spring Boot Test · springdoc-openapi 2.8.9.
**Forbidden:** Node.js, Express, MongoDB, React, Next.js, Thymeleaf, PHP, Python, Firebase, Lombok (project choice), payment gateways, any pricing/hourly-rate feature.
Packaging: **WAR** (JAR does not serve JSP). Modular monolith, constructor injection, no business logic in controllers.

## 4. Decisions approved by the user (binding)
1. Career/skill **assessment module included** and integrated with matching.
2. **Jitsi** video with **application-level authN/authZ** (public `meet.jit.si` + app gate; self-hosted/JaaS is a documented upgrade path).
3. **Weighted, explainable matching** using real DB data; synopsis "AI" wording documented as rule-based and ML-ready (`MatchingEngine` interface).
4. **ADMIN** is a separate protected role, never self-registrable.
5. **Single `Booking` table**, no separate session table.
6. **No payments, no pricing.**

## 5. Architecture
Layers: JSP → `controller.page` (@Controller) / `controller.api` (@RestController, /api/**) → `service`(+`impl`) → `repository` → MySQL.
Package root `com.mentify`: `config, controller.page, controller.api, service, service.impl, repository, entity, entity.enums, dto, mapper, security, exception, validation, matching, notification, websocket, util`.

**Auth strategy (to implement in Phase 3):** one strategy for JSP and REST – JWT in an `HttpOnly`, `SameSite=Lax` (`Secure` when HTTPS) cookie; stateless (no HTTP session); no tokens in URLs.
CSRF enabled for form POSTs (token in JSP hidden field / meta tag for AJAX). Security config must permit `DispatcherType.FORWARD` and `ERROR` or JSP forwards return 403.
WebSocket handshake carries the cookie; a `ChannelInterceptor` authenticates CONNECT and authorises SUBSCRIBE/SEND.
Roles via `ROLE_*` authorities; `@PreAuthorize`. `ApiExceptionHandler` handles REST errors; Security's AccessDenied/Authentication handlers must be added consistently (JSON for /api, error.jsp/redirect for pages).
Admin account: created at startup **only** if `MENTIFY_ADMIN_EMAIL` and `MENTIFY_ADMIN_PASSWORD` env vars are set; never hardcoded.

**Time:** `LocalDateTime` everywhere in zone `mentify.timezone` (Asia/Kolkata); one injected `Clock` bean; JVM default zone set in `AppConfig`.
**JPA:** `open-in-view=false` → services must return DTOs/fully loaded data to JSP. Enums stored as VARCHAR (`@JdbcTypeCode(SqlTypes.VARCHAR)`).

## 6. Database (19 tables) – see `docs/database/ER_DIAGRAM.md`
Entities: Role, User, Department, Category, Skill, MentorProfile, MenteeProfile, CareerAssessment, Availability, MentorshipConnection, Booking, Conversation, Message, Review, Notification.
Join/collection tables: mentor_skills, mentee_interests, assessment_target_skills, assessment_preferred_days.
Deviations from Phase 1 doc: connection/booking/message/review reference `users`; availability references `mentor_profiles`; message time = `created_at`; no MentorSkill/MenteeInterest entities (plain many-to-many).
Double booking: (a) `BookingService` must run in a transaction with a lock and validate availability + conflicts; (b) `BookingSlotGuard` adds MySQL generated column `active_slot` (= `start_at` while REQUESTED/CONFIRMED else NULL) with `UNIQUE(mentor_id, active_slot)`.
Reviews: one per booking (unique), COMPLETED bookings only, rating CHECK 1..5.
Booking statuses: REQUESTED → CONFIRMED | REJECTED | CANCELLED → COMPLETED. Connection: PENDING → ACCEPTED | REJECTED | WITHDRAWN.

## 7. Design specs for upcoming phases (binding)
**Matching (Phase 5)** – `MatchingEngine` interface; `WeightedScoringEngine` impl; weights total 100:
skills 35 · career interest/category 20 · department 15 · experience 10 · availability 10 · preferences 10.
Inputs come only from the DB: mentee interests ∪ assessment target skills vs mentor skills (overlap ratio, list matched skills);
assessment `targetCategory` vs mentor category; mentee department vs mentor department; mentee `currentLevel` vs mentor `yearsExperience`
(required years BEGINNER 2, INTERMEDIATE 5, ADVANCED 8, score = min(1, years/required)); assessment preferred days + time band vs mentor active `Availability` windows;
communication mode (ANY matches all). **If a mentee input is missing, that criterion is excluded and the remaining weights are re-normalised to 100** (never invent a default score).
Result DTO: mentor, percentage, per-criterion points and a human-readable reason list ("Shares 3 of your skills: Java, Docker, Git"). Mentees without an assessment are prompted to take it.
Assessment = guided form (target field, goal, current level, target skills, preferred days/time) stored in `CareerAssessment`; retaking replaces answers.

**Video (Phase 8)** – room = `Booking.jitsiRoomId` (unguessable, generated once). Page `/sessions/{id}/video` must verify: authenticated, user is the booking's mentor or mentee (`Booking.isParticipant`),
status CONFIRMED, now within [start − `joinEarlyMinutes`, end + `joinLateMinutes`] (properties under `mentify.jitsi.*`), then render the Jitsi IFrame API with the room name and the user's display name.
Anyone else gets 403. Never expose the room id in any page/API the user is not authorised for. Honest limitation to document: with public meet.jit.si the room is protected by the app gate + 128-bit random name, not by Jitsi itself; JaaS/self-hosted Jitsi with JWT would enforce it at the Jitsi side. Must be tested in two real browsers before claiming it works.

**Chat (Phase 7)** – one `Conversation` per ACCEPTED connection; only its mentor/mentee may subscribe/send; persist then broadcast; read receipts via `Message.readAt`.
**Reminders (Phase 6)** – `@Scheduled` job creates `Notification` rows at 24 h and 15 min before start using `reminder24hSent` / `reminder15mSent` flags.

## 8. Implemented so far – all files
Phase 2 files unchanged unless listed under Phase 3. Phase 2: root files, `application.properties`, `static/css/mentify.css`, JSP fragments + landing + error, `MentifyApplication`,
`config/{AppConfig,MentifyProperties,DataInitializer,BookingSlotGuard}`, `HomeController`, `dto/ApiError`, exceptions (`MentifyException`, `ResourceNotFound`, `BadRequest`, `Conflict`, `ForbiddenOperation`, `ApiExceptionHandler`, `WebExceptionHandler`),
15 entities + 9 enums, 15 repositories, `package-info.java` in still-empty packages, Phase 2 tests, docs.

**Phase 3 (new/changed):**
- `security/`: `AuthenticatedUser`, `CustomUserDetailsService`, `JwtService`, `AuthCookieManager`, `JwtAuthenticationFilter`, `CsrfCookieFilter`, `RestAwareEntryPoint`, `RestAwareAccessDeniedHandler`, `SecurityConfig`.
- `service/AuthService`, `service/impl/AuthServiceImpl`; `config/AdminSeeder`; `exception/UnauthorizedException`; `ApiExceptionHandler` (+403/401 handlers); `MentifyProperties` (+`Jwt`, `Admin`).
- `dto/{RegisterRequest,LoginRequest,UserSummary}`.
- `controller/api/AuthApiController` (/api/auth/register|login|logout|me); `controller/page/{AuthPageController,DashboardController,CurrentUserAdvice}`.
- JSP: `public/{login,register}.jsp`, `{mentee,mentor,admin}/dashboard.jsp` (placeholders), `fragments/navbar.jsp` (role-aware), `public/landing.jsp` (CTA).
- pom: security starter, jjwt 0.12.6 (api/impl/jackson), spring-security-test. `application.properties`/`application-test.properties`/`.env.example` updated.
- Tests: `security/JwtServiceTest`, `service/AuthServiceTest`, `config/AdminSeederTest`, `security/AuthSecurityIntegrationTest`; `ExceptionHandlingTest` edited.
- Docs: `docs/testing/PHASE3_VERIFICATION.md`.

**Phase 4 (new/changed):**
- Entity change: `MenteeProfile` + `institution`, `mentorshipNeeds`, `targetCategory`, `skills` (table `mentee_skills`). 20 tables now. `docs/database/phase4-migration.sql` (only for manual DDL).
- `repository/MentorSpecifications`; `MentorProfileRepository` is a `JpaSpecificationExecutor`.
- `service/{MentorProfileService,MenteeProfileService,MentorDiscoveryService,RecommendationService,ReferenceDataService}` + `service/impl/*`; `mapper/ProfileMapper`; `util/FormErrors`.
- `matching/{MatchingEngine,WeightedScoringEngine,Weights,MenteeInput,MentorInput,MatchResult,CriterionScore}`.
- `dto/{MentorProfileForm,MenteeProfileForm,MentorProfileView,MenteeProfileView,MentorSearchCriteria,PageResult,RecommendationView,RecommendationResult}`.
- Pages: `GET /mentor/profile`, `GET|POST /mentor/profile/edit`, `GET /mentee/profile`, `GET|POST /mentee/profile/edit`, `GET /mentee/mentors` (q, categoryId, skillIds, minYears, availability=available|all, sort=experience|rating|name, page),
  `GET /mentee/mentors/{id}`, `GET /mentee/recommendations`, dashboards show profile + top-3 recommendations.
- REST: `GET|PUT /api/mentor/profile`, `GET|PUT /api/mentee/profile`, `GET /api/mentee/mentors`, `GET /api/mentee/mentors/{id}`, `GET /api/mentee/recommendations?limit=`. PUT needs the CSRF token like any state-changing request.
- JSP: `mentor/{profile,profile-edit}`, `mentee/{profile,profile-edit,mentors,mentor-detail,recommendations}`, `fragments/{mentor-card,recommendation-list}`; dashboards rewritten; navbar role links.
- Config: `mentify.matching.weight-skills|interests|expertise|experience` (35/30/20/15, normalised).
- Tests (57 methods): `matching/WeightedScoringEngineTest`, `repository/MentorSpecificationsTest`, `service/{ProfileServicesIntegrationTest,DiscoveryAndRecommendationIntegrationTest}`, `controller/{ProfilePagesIntegrationTest,ProfileApiIntegrationTest}`, `support/TestFixtures`.

**Phase 4 matching algorithm (rule-based, not AI/ML):** ratio per criterion in [0,1]:
skills = |mentee skills n mentor skills| / |mentee skills|; interests = |mentee interests n mentor skills| / |mentee interests|;
expertise = (2*[field equal] + 1*[department equal]) / (2*[mentee set field] + 1*[mentee set department]); experience = min(1, mentor years / suggested years for education level (UG 3, PG 5, PhD 8, WORKING_PROFESSIONAL 8, OTHER 5)).
Criteria whose mentee input is missing are excluded; remaining weights are normalised to 100; percentage = round(sum of 100*w*ratio / sum of applicable w). Ties: raw score, mentor years, id.
Mentors with `acceptingRequests=false` or a disabled account are not recommended. The 6-criterion design in section 7 is the later extension.

**Phase 5 (new/changed):** no schema change (entities `MentorshipConnection`, `Availability`, `Booking` and `BookingSlotGuard` already existed from Phase 2 and are reused).
- `scheduling/{BookingPolicy,WeeklyWindow,Interval,SlotRules}` (pure rules; `BookingPolicy` binds `mentify.booking.min-lead-minutes=60`, `max-advance-days=60`, `allowed-durations=30,45,60,90`, `slot-horizon-days=14`).
- Repositories: `UserRepository.findByIdForUpdate` (PESSIMISTIC_WRITE); `MentorshipConnectionRepository`, `AvailabilityRepository`, `BookingRepository` finders and overlap queries.
- `service/{ConnectionService,AvailabilityService,BookingService}` + `service/impl/*`; `mapper/SchedulingMapper`; `util/FlashActions`;
  `dto/{ConnectionRequestForm,AvailabilityForm,BookingRequestForm,ConnectionView,AvailabilityView,SlotView,DaySlotsView,BookingView}`.
- Pages (mentee): `POST /mentee/mentors/{profileId}/request`, `GET /mentee/connections`, `POST /mentee/connections/{id}/withdraw`, `GET|POST /mentee/mentors/{profileId}/book`, `GET /mentee/bookings`, `POST /mentee/bookings/{id}/cancel`.
- Pages (mentor): `GET /mentor/requests`, `POST /mentor/requests/{id}/accept|reject`, `GET|POST /mentor/availability`, `POST /mentor/availability/{id}/delete|enable|disable`, `GET /mentor/bookings`, `POST /mentor/bookings/{id}/confirm|reject|cancel|complete`.
- REST: `POST /api/mentee/mentors/{profileId}/connection`, `GET /api/mentee/connections`, `POST /api/mentee/connections/{id}/withdraw`, `GET /api/mentor/connections`, `POST /api/mentor/connections/{id}/accept|reject`;
  `GET|POST /api/mentor/availability`, `DELETE /api/mentor/availability/{id}`, `PUT /api/mentor/availability/{id}/active?value=`, `GET /api/mentee/mentors/{profileId}/slots`;
  `POST /api/mentee/mentors/{profileId}/bookings`, `GET /api/mentee/bookings`, `POST /api/mentee/bookings/{id}/cancel`, `GET /api/mentor/bookings`, `POST /api/mentor/bookings/{id}/confirm|reject|cancel|complete`.
- JSP: `mentee/{connections,book,bookings}`, `mentor/{requests,availability,bookings}`, `fragments/booking-list`; `mentee/mentor-detail` (Request / Withdraw / Book block), navbar and dashboards (pending-request count).
- Tests (57 methods): `scheduling/SlotRulesTest`, `service/{ConnectionServiceIntegrationTest,AvailabilityAndBookingIntegrationTest}`, `controller/{SchedulingPagesIntegrationTest,SchedulingApiIntegrationTest}`; `support/TestFixtures` extended.
- Rules: see DEVELOPMENT_LOG 2026-12-06 ("Rules implemented"). Booking transaction: lock mentor `users` row, validate, insert, `@Transactional(isolation = READ_COMMITTED)` (needed on MySQL, proven by `docs/database/mysql8-check/05-booking-race.sh`).
- `BookingSlotGuard` (Phase 2) is the DB-level net for identical start times and is disabled in H2 tests; overlap rules are enforced in `BookingService`.

## 9. Dependencies in pom (Phase 2)
starter-web, -validation, -websocket, -data-jpa, tomcat-embed-jasper, jakarta.servlet.jsp.jstl-api 3.0.0, org.glassfish.web:jakarta.servlet.jsp.jstl 3.0.1, mysql-connector-j (runtime),
springdoc-openapi-starter-webmvc-ui 2.8.9, starter-tomcat (provided), starter-test + h2 (test).
**Added in Phase 3:** `spring-boot-starter-security`, `spring-security-test` (test), `io.jsonwebtoken:jjwt-api/-impl/-jackson` 0.12.6. `spring-security-taglibs` intentionally not used (JSPs use `${currentUser}` from `CurrentUserAdvice`).

## 10. Configuration
`.env` (git-ignored, copy from `.env.example`) is imported via `spring.config.import=optional:file:.env[.properties]`; must be started from the project root. `DB_PASSWORD` has **no default** (startup fails without it – intended).
Keys: `DB_URL, DB_USERNAME, DB_PASSWORD, DDL_AUTO, JWT_SECRET, JWT_EXPIRY_MINUTES, COOKIE_SECURE, MENTIFY_ADMIN_EMAIL, MENTIFY_ADMIN_PASSWORD, JITSI_DOMAIN`. `JWT_SECRET` (>=32 bytes, **required, no default**), `JWT_EXPIRY_MINUTES`, `COOKIE_SECURE`, `MENTIFY_ADMIN_*` are consumed since Phase 3. Local MySQL runs on **port 3307** (set `DB_URL` accordingly).

## 11. Status (be strict about these words)
| Item | Implemented | Compiled | Tests run | Manually verified |
|---|---|---|---|---|
| Phase 2 foundation | yes | yes (owner) | yes (owner) | partly (owner) |
| Phase 3 auth & security (+ logout fix) | yes | yes (owner) | yes: part of the owner's 121-test BUILD SUCCESS | not reported |
| Phase 4 profiles, discovery, matching | yes | yes (owner: BUILD SUCCESS) | yes (owner reports 121 tests, 0 failures/errors/skipped) | app started locally (owner); **browser and database walkthrough NOT fully completed** |
| Phase 5 connections, availability, booking | yes | **NO** (parser check of 159 files; `scheduling` package compiled with javac) | **NO** (57 methods written; 28-check harness of the pure rules passed) | **NO** for app/browser; SQL, guard and race behaviour checked on a real MySQL 8.0.46 with hand-written tables |
| Notifications/reminders, reviews, admin, chat, Jitsi, assessment | no | - | - | - |
Owner-reported results were not seen as logs by the assistant. Likely first-build trouble spots for Phase 5: MockMvc/JSON assertions in `SchedulingApiIntegrationTest`; `LocalTime`/`LocalDateTime` form binding; detached `Booking` creation in `AvailabilityAndBookingIntegrationTest`; `isolation = READ_COMMITTED` on `BookingServiceImpl.request`.

## 12. Known bugs / limitations
- FIXED 2026-12-02: `POST /api/auth/logout` and page `POST /logout` were not permitted for callers without a valid token (401). Now `permitAll` for POST on those two paths (see DEVELOPMENT_LOG). Awaiting owner's `mvn clean verify` to confirm.
- Phase 5 limitations: no notifications yet (mentors must open Requests/Sessions to see new items); no reschedule; an accepted connection cannot be ended; removing/switching off a window does not cancel existing bookings; booking needs only an ACCEPTED connection (a mentor who later stops accepting new mentees can still be booked by connected mentees);
  window creation is not locked against two simultaneous adds (overlap check only); slot list shows the window's slot length; all times use the server time zone (Asia/Kolkata); `Availability.dayOfWeek` has no `@JdbcTypeCode(VARCHAR)` (Hibernate may create a native MySQL ENUM column; works, unlike the other enums which are VARCHAR); the Jitsi room id exists on every booking but the video page is not built.
- Admin dashboard is a placeholder. No connection/booking/chat/video/review/assessment features yet. 
- Rating fields exist but are always 0 until reviews are implemented. Skill filter is 'any of'. Discovery sorting by rating is meaningless until reviews exist.
- Name search matches the mentor's full name only. No availability-window filter (availability slots arrive with booking).
- CSRF token for AJAX is not wired yet (forms only); when JS needs it, put `${_csrf.token}` / `${_csrf.headerName}` in a meta tag (token is XOR-masked, so do not read the raw cookie).
- Swagger UI cannot call CSRF-protected endpoints other than /api/auth/*.
- Error pages (ERROR dispatch) always render the logged-out navbar.
- Bootstrap loads from CDN.

## 13. Current phase and exact next task
**Gate:** owner (1) finishes the Phase 4 browser/database walkthrough (docs/testing/PHASE4_VERIFICATION.md) and (2) runs docs/testing/PHASE5_VERIFICATION.md (`mvn clean verify` expecting 178 tests, `SHOW CREATE TABLE bookings`, two-browser walkthrough) and reports. Fix failures first and log them.
**Then (owner priority order): notifications + reminders + reviews** - `NotificationService` (Notification rows for connection requested/accepted/rejected, booking requested/confirmed/cancelled), `@Scheduled` reminder job at 24 h and 15 min before CONFIRMED sessions using
`Booking.reminder24hSent/reminder15mSent`, notification bell/list pages; `ReviewService` (COMPLETED bookings only, one review per booking, mentee reviews mentor, updates `MentorProfile.avgRating/reviewCount`). Then admin, chat, Jitsi (room id already on `Booking`), assessment (see sections 6-7).
