# Mentify – PROJECT HANDOFF (master technical memory)

Last updated: 2026-11-29 · Current phase: **Phase 4 (profiles, discovery, rule-based matching) complete in code, build UNVERIFIED**. Owner reports Phase 3 verified (25 tests, BUILD SUCCESS - not independently seen) · Next: owner verifies Phase 4, then booking/connections.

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
| Phase 3 auth & security | yes | owner reports yes | owner reports 25 tests passed (no log seen; my delivery had ~43 test methods, so local copy may differ) | not reported |
| Phase 4 profiles, discovery, matching | yes | **NO** (parser check of 128 files; `matching` package compiled with javac against Spring stubs) | **NO** (57 methods written; engine numbers reproduced in a harness only) | **NO** |
| Phases 5+ (connections, availability, booking, reminders, notifications, reviews, admin, chat, Jitsi, assessment) | no | - | - | - |
Likely first-build trouble spots: JPA Criteria generics in `MentorSpecifications`; `@ModelAttribute` validation errors in the API test (expects 400); Jackson/MockMvc JSON assertions; H2 `LIKE ESCAPE`; JSP EL (`form.skillIds.contains(...)`).

## 12. Known bugs / limitations
- FIXED 2026-12-02: `POST /api/auth/logout` and page `POST /logout` were not permitted for callers without a valid token (401). Now `permitAll` for POST on those two paths (see DEVELOPMENT_LOG). Awaiting owner's `mvn clean verify` to confirm.
- Admin dashboard is a placeholder. No connection/booking/chat/video/review/assessment features yet. Mentor detail page has no 'request mentorship' button yet.
- Rating fields exist but are always 0 until reviews are implemented. Skill filter is 'any of'. Discovery sorting by rating is meaningless until reviews exist.
- Name search matches the mentor's full name only. No availability-window filter (availability slots arrive with booking).
- CSRF token for AJAX is not wired yet (forms only); when JS needs it, put `${_csrf.token}` / `${_csrf.headerName}` in a meta tag (token is XOR-masked, so do not read the raw cookie).
- Swagger UI cannot call CSRF-protected endpoints other than /api/auth/*.
- Error pages (ERROR dispatch) always render the logged-out navbar.
- Bootstrap loads from CDN.

## 13. Current phase and exact next task
**Gate:** owner runs `docs/testing/PHASE4_VERIFICATION.md` (`mvn clean verify`, run, browser checks) and reports; fix failures first and log them. If the owner's local Phase 3 differs from the Phase 3 ZIP, obtain the current ZIP first.
**Then (owner priority order): connections + availability + session booking** - `ConnectionService` (PENDING->ACCEPTED/REJECTED/WITHDRAWN; button on mentor detail page), mentor `Availability` management page, `BookingService`
(transaction + conflict validation, `BookingSlotGuard`), mentor/mentee booking pages; then notifications + reviews, admin, chat, Jitsi, assessment (see sections 6-7).
