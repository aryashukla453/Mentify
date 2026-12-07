# Mentify – Development Log

Chronological record. Newest entries at the bottom.

---

## 2026-11-29 – Phase 1: Analysis (completed, approved)
**Done**
- Read the approved synopsis (19 slides) and the Master Development Prompt.
- Cloned and analysed MentorIQ (Next.js + Express + MongoDB). Backend fully read; Next.js frontend only spot-checked.
- Produced `docs/architecture/PHASE1_ANALYSIS.md`: requirement table, 14 verified defects in the original, migration mapping,
  entity design with ER diagram, architecture, package structure, UI page list, roadmap, risks.

**Key findings** (see analysis): self-service admin registration, no request-accept flow, no availability or double-booking checks,
mass-assignment in session update, unauthenticated Socket.IO, matching scores clamped to 70-100, review/session rules removed,
no video/reminders/admin. Conclusion: rewrite guided by the original, not a port.

**Decisions approved by the user (all six defaults)**
1. Include the Skill & Career Assessment module, integrated with the matching engine.
2. Jitsi video with application-level authentication and authorization (public meet.jit.si + app gate).
3. Explainable weighted matching scorer; synopsis "AI" wording documented as rule-based and ML-ready.
4. ADMIN kept as a separate, protected, non-self-registrable role.
5. Single `Booking` table (no separate session table).
6. No payment gateway and no pricing/hourly-rate functionality anywhere.

---

## 2026-11-29 – Phase 2: Project foundation (code complete; build NOT verified)
**Done**
- Maven project `com.mentify:mentify`, Spring Boot parent 3.5.6, Java 21, **WAR packaging**.
- JSP configuration: `tomcat-embed-jasper`, Jakarta JSTL API 3.0.0 + Glassfish impl 3.0.1, `spring-boot-starter-tomcat` provided,
  `SpringBootServletInitializer`, view prefix `/WEB-INF/jsp/`, whitelabel error page disabled so `error.jsp` is used.
- `application.properties` with env-var placeholders (no credentials in the repo), `.env` import, `.env.example`.
- 9 enums, `BaseEntity`, 15 entities (incl. `CareerAssessment`), 15 repositories.
- Exception framework: `MentifyException` + 4 subclasses, `ApiExceptionHandler` (JSON `ApiError`), `WebExceptionHandler` (error.jsp).
- `DataInitializer` (roles, departments, categories, skills; idempotent), `BookingSlotGuard` (MySQL generated column + unique index
  for double-booking; disabled for H2 tests), `AppConfig` (Clock + default time zone), `MentifyProperties`.
- JSP: header / navbar / alerts / footer fragments, landing page, error page, `mentify.css` (blue/white theme).
- Tests: context load, JSP view resolution, exception handlers (REST JSON + page), data seeding + idempotency, full entity graph
  and unique-constraint tests on H2.
- Docs: README, PROJECT_HANDOFF, NEXT_SESSION_PROMPT, this log, ER diagram, init SQL, verification checklist.

**Environment limits discovered**
- Sandbox has Java 21 but no Maven, and Maven Central is unreachable, so nothing could be compiled against Spring or run.
- Verification actually performed: JDK parser check of all 70 `.java` files (0 syntax errors); `pom.xml` well-formed XML.
- NOT performed: `mvn compile/test/package`, application startup, JSP rendering, MySQL DDL, any test execution.

**Errors encountered and fixed during the session**
- `mkdir -p a/{b,c}` under `/bin/sh` created literal brace-named directories and some file writes failed; removed the bad
  directories and re-created everything with bash.
- Review of own tests found two defects before delivery: probe controllers would have been registered twice (component scan + `@Import`),
  and a shared H2 database name would let one cached Spring context wipe another's data. Fixed (removed `@Import`;
  unique `jdbc:h2:mem:mentify-${random.uuid}` per context; `@DataJpaTest` uses its own embedded DB).

**Technical decisions**
- Plain Java getters/setters, no Lombok (fewer moving parts, easy to explain in viva).
- Schema via Hibernate `ddl-auto=update` for development; `@JdbcTypeCode(SqlTypes.VARCHAR)` on enum columns to avoid MySQL native ENUMs.
  A generated `schema.sql` from real MySQL is a Phase 11 deliverable (hand-written DDL could not be validated here).
- `spring.jpa.open-in-view=false`: JSP pages must receive DTOs or fully loaded data from services.
- Connections, bookings, messages, reviews reference `users`; availability references `mentor_profiles`.
- Message send time is `created_at` (no separate `sent_at`).
- Matching uses mentor skills as a many-to-many with `Skill` (no separate MentorSkill entity); same for mentee interests.
- Landing navbar only links to pages that exist now (Home, API Docs); Login/Register links arrive with Phase 3.

**Pending / next**
- User runs `mvn clean verify`, `mvn spring-boot:run`, and the browser/MySQL checks in `docs/testing/PHASE2_VERIFICATION.md`,
  and reports results. Fix anything that fails before starting Phase 3.
- Phase 3: authentication and security.

---

## 2026-11-29 (continuation, new Claude account) – Phase 3: Authentication & Security (code complete; build NOT verified)
**Start-of-session audit (facts, not assumptions)**
- The uploaded ZIP `Mentify-Java-phase2.zip` contained exactly the Phase 2 code: 70 `.java` files, **no** security, JWT, auth service,
  auth controller, login/register JSP or dashboard files. The previous account's claims ("101 files syntax-checked", "2 unit + 2 integration
  test classes planned") describe Phase 3 work that was **not included in the ZIP**, so Phase 3 was re-implemented from the specification in
  `PROJECT_HANDOFF.md` section 13. Nothing of it was assumed to exist.
- Owner reported that `mvn clean verify` previously passed for the Phase 2 code (owner's statement; not re-verified here).
- Sandbox again had Java 21 JRE modules but no Maven and no Maven Central access.

**Done (Phase 3)**
- pom: `spring-boot-starter-security`, `jjwt-api/impl/jackson 0.12.6`, `spring-security-test`. (`spring-security-taglibs` deliberately NOT added, see decisions.)
- Security: `JwtService` (HS256, >=32-byte secret enforced at startup, Clock-based, rejects tampered/expired/other-algorithm tokens),
  `AuthCookieManager` (HttpOnly, SameSite=Lax, Secure on HTTPS or `COOKIE_SECURE`), `JwtAuthenticationFilter` (cookie -> SecurityContext, DB lookup per request so
  disabled/deleted users lose access immediately), `CustomUserDetailsService`, `AuthenticatedUser`, `CsrfCookieFilter`,
  `RestAwareEntryPoint` (401 JSON for /api, redirect to /login for pages), `RestAwareAccessDeniedHandler` (403 JSON / error.jsp), `SecurityConfig`
  (stateless, CSRF cookie repository, FORWARD+ERROR permitted, URL rules by role, BCrypt).
- `AuthService`/`AuthServiceImpl`: register (role whitelist MENTEE/MENTOR only, email normalised + unique, 72-byte BCrypt limit, race-safe), login (same error for unknown
  email and wrong password, dummy-hash timing equalisation, disabled check only after correct password).
- `AdminSeeder`: admin account from env vars only; never overwrites; password never logged.
- Controllers: `AuthApiController` (/api/auth/register|login|logout|me, Swagger-annotated), `AuthPageController` (/login, /register, /logout [POST], /dashboard),
  `DashboardController` (placeholder dashboards), `CurrentUserAdvice` (`${currentUser}` for all JSPs).
- `ApiExceptionHandler` now maps `AccessDeniedException`->403 and `AuthenticationException`->401 (otherwise @PreAuthorize failures became 500). New `UnauthorizedException`.
- JSP: `public/login.jsp`, `public/register.jsp`, `{mentee,mentor,admin}/dashboard.jsp`, navbar now role-aware, landing has CTA buttons.
- Config: `application.properties` (`mentify.jwt.*`, `mentify.admin.*`; `JWT_SECRET` has no default), test profile secret, `.env.example`, `MentifyProperties` extended.
- Tests written: `JwtServiceTest`, `AuthServiceTest` (Mockito), `AdminSeederTest` (Mockito), `AuthSecurityIntegrationTest` (MockMvc + H2). `ExceptionHandlingTest` edited (`@WithMockUser`, `csrf()`).

**Verification actually performed**
- JDK parser check (`javax.tools` JavacTask.parse) of all 90 `.java` files: 0 syntax errors. Unused-import scan: none.
- NOT performed: compilation, any test execution, startup, JSP rendering, MySQL.

**Technical decisions**
- Used a `@ControllerAdvice` exposing `${currentUser}` instead of the Spring Security JSP taglib (`sec:`): avoids a new dependency and any TLD-scanning
  risk in the executable WAR. Role-aware navbar uses plain JSTL.
- Registration `role` is a validated String (`MENTEE|MENTOR`), re-checked in the service; ADMIN/ROLE_ADMIN/unknown are rejected with 400.
- Tomcat 10.1 EL cannot read Java record accessors, so JSPs never read record fields; forms are re-filled from `${param.*}`.
- CSRF is enforced for every state-changing request except `POST /api/auth/{login,register,logout}`.
- JWT filter is not a Spring bean (prevents double registration as a servlet filter).

**Pending / next**
- Owner runs `docs/testing/PHASE3_VERIFICATION.md`; fix any failures first.
- Phase 4: profiles + skill/career assessment (see PROJECT_HANDOFF section 13).

---

## 2026-11-29 (continuation) - Phase 4: Profiles, Mentor Discovery, Rule-based Matching (code complete; build NOT verified)
**Starting point**
- Owner reported Phase 3 passed `mvn clean verify` (25 tests, WAR, BUILD SUCCESS). Work was built on my earlier Phase 3 ZIP (about 43 Phase 3 test methods),
  so the owner's local copy may differ. This is recorded as a risk; no local Phase 3 evidence (logs) was provided.
- Sandbox: Java 21 modules only; no Maven, no Maven Central. Nothing could be built with Spring.

**Done**
- Entities reused: `MentorProfile`, `MenteeProfile`, `Skill`, `Category`, `Department` (no new entity). `MenteeProfile` extended with `institution`, `mentorshipNeeds`,
  `targetCategory` (FK categories) and `skills` (new join table `mentee_skills`) so the mentee can store skills, interests (existing `mentee_interests`) and the field where mentorship is needed.
- Repositories: `MentorProfileRepository` (+`JpaSpecificationExecutor`, `findByAcceptingRequestsTrueAndUserEnabledTrue`), `findByName` on Category/Department, `MentorSpecifications` (dynamic filters).
- Services (interface + impl): `MentorProfileService`, `MenteeProfileService` (ownership by authenticated user id, role check, validated reference ids, race-safe create),
  `MentorDiscoveryService` (search, 9 per page, sort, detail), `RecommendationService`, `ReferenceDataService`.
- Matching: `MatchingEngine`, `WeightedScoringEngine`, `Weights`, `MenteeInput`, `MentorInput`, `MatchResult`, `CriterionScore` (pure Java, no JPA).
  Weights configurable via `mentify.matching.weight-*` (defaults 35/30/20/15).
- DTOs: forms (`MentorProfileForm`, `MenteeProfileForm`), views, `MentorSearchCriteria`, `PageResult`, `RecommendationView/Result`. `ProfileMapper`.
- Controllers: page (`MentorProfilePageController`, `MenteeProfilePageController`, `MentorDiscoveryPageController`, `DashboardController` updated) and REST
  (`MentorProfileApiController`, `MenteeProfileApiController`, `MentorDiscoveryApiController`).
- JSP: mentor `profile`, `profile-edit`, `dashboard`; mentee `profile`, `profile-edit`, `dashboard`, `mentors` (discovery), `mentor-detail`, `recommendations`;
  fragments `mentor-card`, `recommendation-list`; navbar links per role; CSS additions.
- Tests (57 methods, written, NOT run): `WeightedScoringEngineTest`, `MentorSpecificationsTest` (@DataJpaTest), `ProfileServicesIntegrationTest`,
  `DiscoveryAndRecommendationIntegrationTest`, `ProfilePagesIntegrationTest`, `ProfileApiIntegrationTest`; helper `support/TestFixtures`. `AdminSeederTest` updated for the new `MentifyProperties` constructor.
- Docs: `PHASE4_VERIFICATION.md`, `phase4-migration.sql`, ER diagram notes.

**Verification actually performed**
- JDK parser check: 128 `.java` files, 0 syntax errors; unused-import scan clean.
- Real `javac` compile of the `matching` package against stubbed Spring annotations, and a harness run reproducing every number asserted in `WeightedScoringEngineTest` (all matched).
- NOT performed: full Maven compile, test execution, startup, JSP rendering, MySQL.

**Self-review defects found and fixed before delivery**
- Duplicate `Scored` record in the engine (local + nested) would not have compiled; removed the local one.
- API test replaced a skill id inside a JSON string, which could also change the category id; replaced with an explicit JSON builder.

**Technical decisions**
- Edit URLs carry no profile id; the profile is always looked up by the authenticated user's id (ownership by construction), plus a role check in the service. Forged `id/userId` form params are ignored (tested).
- Skill filter uses an EXISTS sub-query (not JOIN + DISTINCT) to keep paging/sorting valid on MySQL. Skill filter semantics: mentor has ANY selected skill. LIKE uses escape char `!`.
- Matching is rule-based, NOT AI/ML. Four criteria (skills, interests, expertise = field x2 + department x1, experience vs education stage); missing mentee inputs are excluded and weights re-normalised to 100; only mentors accepting requests with enabled accounts are recommended.
- Phase 4 matching has 4 criteria as requested by the Phase 4 brief; the earlier 6-criterion design (assessment, availability windows, communication) is deferred to a later phase.
- JSPs read DTO classes with getters (records are not readable by Tomcat 10.1 EL). Checkbox booleans use the Spring `_field` marker.

**Pending / next**
- Owner runs `docs/testing/PHASE4_VERIFICATION.md`, pastes results; fix failures first.
- Next batch: connection requests + mentor availability + session booking (Phase 6 scope).

---

## 2026-12-02 - Bug fix: `AuthSecurityIntegrationTest.apiLogoutClearsTheCookie` returned 401 instead of 204
**Reported by owner (from a real `mvn clean verify` run):** `POST /api/auth/logout` -> 401.
**Trace of the request** (anonymous caller, no cookie): `CsrfFilter` -> path is on the CSRF ignore list, passes; `JwtAuthenticationFilter` -> no cookie, stays anonymous;
`AuthorizationFilter` -> only `/api/auth/login` and `/api/auth/register` were permitted, logout fell through to `anyRequest().authenticated()` -> anonymous denied ->
`RestAwareEntryPoint` wrote the 401 JSON. The controller (`cookieManager.clear()`, 204) was never reached.
**Root cause:** my Phase 3 `SecurityConfig` exempted logout from CSRF but never permitted it in `authorizeHttpRequests` (CSRF and authorization are separate checks). The unit-level reading "logout needs no token" was applied to one check only.
**Real-world impact beyond the test:** a user whose token had expired or was invalid could not clear the stale cookie. The same gap existed for the page logout `POST /logout` (redirected to /login without clearing the cookie).
**Fix (1 line of rules + imports):** `SecurityConfig` now has `.requestMatchers(HttpMethod.POST, "/api/auth/logout", "/logout").permitAll()`. POST only; GET on the same paths stays protected.
CSRF is NOT weakened: `/api/auth/logout` was already CSRF-exempt (logout only clears a cookie); `/logout` (page form) still requires the CSRF token. Authentication/authorization of every other URL is unchanged.
**Tests added to `AuthSecurityIntegrationTest`** (the failing test is unchanged and kept): `apiLogoutWithValidSessionClearsTheCookieWithSecureFlags`, `apiLogoutWorksEvenWhenTheTokenIsInvalidOrExpired`,
`openingLogoutDidNotOpenOtherMethodsOrPaths`, `pageLogoutWithExpiredTokenStillClearsTheCookieAndRedirects`, `pageLogoutStillRequiresACsrfToken`.
**Verification actually performed:** the uploaded ZIP was byte-identical (all `src/` files and `pom.xml`) to the Phase 4 delivery; JDK parser check of 128 files passed; import scan clean.
**NOT performed:** `mvn clean verify` (the assistant's sandbox cannot reach Maven Central). The fix is derived from reading the filter-chain rules, not from a green build.

---

## 2026-12-04 - Step A (Phase 4 verification gate): audit and runbook
- Audit: uploaded `Mentify-Java-phase4-logoutfix.zip` is byte-identical to my last delivery (every file; no local edits, no `target/`). 121 `@Test` methods in total. Docs and source agree on structure; only the status wording was stale (updated).
- Owner statement: the application was launched locally. Not independently seen; implies the main sources compile and (if MySQL was used) Hibernate created the Phase 4 schema. Test sources and test results are still unreported.
- Added `scripts/verify-phase4.ps1` (runs `mvn clean verify`, writes `verify-build.log` + `verify-summary.txt`; NOT executed by the assistant - no PowerShell/Maven in its sandbox) and a Windows quick path with interpretation rules at the top of `docs/testing/PHASE4_VERIFICATION.md`.
- Step B (connections, availability, booking) is intentionally NOT started until the owner reports the gate results.

---

## 2026-12-06 - Phase 4 verification result recorded (owner) and Phase 5: Connections, Availability, Session Booking (code complete; build NOT verified)
**Phase 4 verification results as reported by the owner (not independently seen):** `mvn clean verify` BUILD SUCCESS; 121 tests, 0 failures, 0 errors, 0 skipped; the application started at localhost:8080.
121 equals the number of `@Test` methods in the delivered tree, so the logout fix (`SecurityConfig` permits `POST /api/auth/logout` and `POST /logout`) is considered confirmed by this full-suite pass (inference).
**The Phase 4 browser walkthrough and database/MySQL checks are NOT fully completed** and are therefore still recorded as not manually verified.
No new ZIP arrived with the Phase 5 request; the newest upload (`Mentify-Java-phase4-logoutfix.zip`) was already audited as byte-identical to my delivery, and Phase 5 was built on it.

**Audit before coding (existing classes reused, nothing duplicated):** `MentorshipConnection` (unique mentor/mentee pair, status, intro, respondedAt), `Availability` (weekly window, slotMinutes, active), `Booking`
(connection, mentor/mentee users, start/end, status, topic, unguessable `jitsiRoomId`), `BookingSlotGuard` (MySQL generated column + unique index), enums `ConnectionStatus`/`BookingStatus`, and three empty repositories.
No entity or schema change was needed.

**Done**
- `scheduling` package (pure Java): `BookingPolicy` (`mentify.booking.*`), `WeeklyWindow`, `Interval`, `SlotRules` (window validation, booking validation, slot generation, overlap).
- Repositories: `UserRepository.findByIdForUpdate` (pessimistic lock), connection/availability/booking finders incl. overlap queries for mentor and mentee.
- Services (+impl): `ConnectionService`, `AvailabilityService`, `BookingService`; `SchedulingMapper`; DTOs (`ConnectionView`, `AvailabilityView`, `SlotView`, `DaySlotsView`, `BookingView`, forms).
- Page controllers: `ConnectionPageController`, `AvailabilityPageController`, `BookingPageController`; `MentorDiscoveryPageController` (detail page now carries the connection state) and `DashboardController` (pending count) extended; `util/FlashActions`.
- REST: `ConnectionApiController`, `AvailabilityApiController`, `BookingApiController`.
- JSP: `mentee/{connections,book,bookings}`, `mentor/{requests,availability,bookings}`, `fragments/booking-list`, Request/Withdraw/Book block on `mentee/mentor-detail`, navbar and dashboard links.
- Tests (57 methods written, NOT run): `SlotRulesTest`, `ConnectionServiceIntegrationTest`, `AvailabilityAndBookingIntegrationTest`, `SchedulingPagesIntegrationTest`, `SchedulingApiIntegrationTest`; `TestFixtures` extended (scheduling helpers; cleanup now deletes bookings, connections, availability first).

**Rules implemented**
- Connections: one row per pair (existing unique constraint); PENDING -> ACCEPTED/REJECTED (mentor), PENDING -> WITHDRAWN (mentee); duplicate PENDING/ACCEPTED -> 409; REJECTED/WITHDRAWN can be re-opened (same row back to PENDING);
  only mentees request, only mentors that accept new mentees and are enabled can be requested; ownership checked against the authenticated user (403 for another user's connection).
- Availability: weekly windows, slot length one of 30/45/60/90, window at least one slot, no overlap on the same weekday (active windows), max 30, own windows only, on/off switch, delete (existing bookings untouched).
- Booking: needs an ACCEPTED connection; duration in the allowed list; start a whole minute, at least 60 min ahead and at most 60 days ahead; same-day finish; must fit inside one active window and start on its slot grid;
  no overlap with the mentor's REQUESTED/CONFIRMED sessions and none with the mentee's own; lifecycle REQUESTED -> CONFIRMED/REJECTED (mentor), cancel by either participant before start, COMPLETED by the mentor after the end.
- Concurrency: `BookingServiceImpl.request` locks the mentor's `users` row (SELECT ... FOR UPDATE), then validates and inserts; `BookingSlotGuard` remains the DB-level safety net for equal start times.

**Defect found by testing on real MySQL 8.0.46 (fixed):** with MySQL's default REPEATABLE READ the second of two racing requests took its snapshot before waiting for the lock, did not see the first booking and saved a partially overlapping session
(the guard only catches identical start times). Reproduced with two sessions (`docs/database/mysql8-check/05-booking-race.sh`); with READ COMMITTED the second request is refused.
Fix: `@Transactional(isolation = Isolation.READ_COMMITTED)` on `BookingServiceImpl.request`. The H2 tests cannot detect this class of bug; the Spring path of the fix has not been run.

**Verification actually performed:** JDK parser check of 159 files (0 errors, no unused imports); real javac compile + 28-check harness of the `scheduling` package; MySQL 8.0.46 checks (constraints, guard, overlap query, race) as above; manual review of every test assertion against the service code.
**NOT performed:** `mvn clean verify`, startup, JSP rendering, browser flow, any test execution of the Phase 5 tests.

**Technical decisions**
- Slots listed to mentees have the window's slot length; the booking form additionally lets the mentee choose a longer allowed duration, validated server-side.
- Time uses the single application `Clock` (Asia/Kolkata); the views carry preformatted date/time strings because JSTL `fmt` cannot format `LocalDateTime`.
- Actor ids always come from the security context; URLs carry only target ids (mentor profile id, connection id, booking id) and every service call verifies ownership/participation.
- Only booking creation uses READ_COMMITTED; other transactions keep the default.

**Pending / next**
- Owner: run `docs/testing/PHASE5_VERIFICATION.md` (build, `SHOW CREATE TABLE bookings`, two-browser walkthrough) and finish the Phase 4 browser/DB walkthrough.
- Next batch (not started): notifications + 24h/15min reminders and reviews (see HANDOFF section 13).
