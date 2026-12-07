# Mentify – PROJECT HANDOFF (master technical memory)

Last updated: 2026-11-29 · Current phase: **Phase 2 complete in code, build UNVERIFIED** · Next: verify Phase 2, then **Phase 3**.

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

## 8. Implemented so far (Phase 2) – all files
Root: `pom.xml`, `.gitignore`, `.env.example`, `README.md`, `PROJECT_HANDOFF.md`, `NEXT_SESSION_PROMPT.md`, `DEVELOPMENT_LOG.md`.
`src/main/resources`: `application.properties`, `static/css/mentify.css`.
`src/main/webapp/WEB-INF/jsp`: `fragments/{header,navbar,alerts,footer}.jsp`, `public/landing.jsp`, `error.jsp` (empty dirs: `error/ mentee/ mentor/ admin/`).
`com.mentify`: `MentifyApplication`; `config/{AppConfig,MentifyProperties,DataInitializer,BookingSlotGuard}`;
`controller/page/HomeController`; `dto/ApiError`; `exception/{MentifyException,ResourceNotFoundException,BadRequestException,ConflictException,ForbiddenOperationException,ApiExceptionHandler,WebExceptionHandler}`;
`entity/{BaseEntity,Role,User,Department,Category,Skill,MentorProfile,MenteeProfile,CareerAssessment,Availability,MentorshipConnection,Booking,Conversation,Message,Review,Notification}`;
`entity/enums/{RoleName,ConnectionStatus,BookingStatus,CommunicationMode,ExperienceLevel,CareerGoal,TimeBand,EducationLevel,NotificationType}`;
`repository/*` (15 interfaces); `package-info.java` in the 10 still-empty packages.
Tests (`src/test`): `MentifyApplicationTests`, `controller/HomeControllerTest`, `exception/{ErrorProbeControllers,ExceptionHandlingTest}`, `config/DataInitializerTest`, `entity/EntityRelationshipTest`; `resources/application-test.properties` (H2, profile `test`).
Docs: `docs/architecture/PHASE1_ANALYSIS.md`, `docs/database/{ER_DIAGRAM.md,init-database.sql}`, `docs/testing/PHASE2_VERIFICATION.md`.

## 9. Dependencies in pom (Phase 2)
starter-web, -validation, -websocket, -data-jpa, tomcat-embed-jasper, jakarta.servlet.jsp.jstl-api 3.0.0, org.glassfish.web:jakarta.servlet.jsp.jstl 3.0.1, mysql-connector-j (runtime),
springdoc-openapi-starter-webmvc-ui 2.8.9, starter-tomcat (provided), starter-test + h2 (test).
**To add in Phase 3:** `spring-boot-starter-security`, `spring-security-test` (test), `io.jsonwebtoken:jjwt-api/-impl/-jackson` 0.12.x, `org.springframework.security:spring-security-taglibs` (for JSP `sec:` tags).

## 10. Configuration
`.env` (git-ignored, copy from `.env.example`) is imported via `spring.config.import=optional:file:.env[.properties]`; must be started from the project root. `DB_PASSWORD` has **no default** (startup fails without it – intended).
Keys: `DB_URL, DB_USERNAME, DB_PASSWORD, DDL_AUTO, JWT_SECRET, JWT_EXPIRY_MINUTES, MENTIFY_ADMIN_EMAIL, MENTIFY_ADMIN_PASSWORD, JITSI_DOMAIN`. JWT/admin keys are not consumed until Phase 3.

## 11. Status
- **Compilation: NOT VERIFIED.** The authoring sandbox had Java 21 but no Maven and no access to Maven Central. Done: JDK parser syntax check (70 files, 0 errors) and pom XML check only.
- **Tests: written, NEVER EXECUTED.** **Startup / JSP rendering / MySQL DDL: NEVER RUN.**
- Guesses most likely to need a fix on first build: (1) dependency versions (Boot 3.5.6, springdoc 2.8.9, JSTL 3.0.0/3.0.1) – bump to versions that exist if Maven can't resolve;
  (2) `@JdbcTypeCode(SqlTypes.VARCHAR)` on `@Enumerated` fields with Hibernate 6.6; (3) `@Check` on `Review`; (4) H2-in-MySQL-mode behaviour in tests;
  (5) JSP error page resolution with `server.error.whitelabel.enabled=false`; (6) `BookingSlotGuard` ALTER statements on MySQL.

## 12. Known bugs / limitations
None known beyond "unverified". Navbar shows only Home and API Docs until Phase 3 adds Login/Register. Bootstrap loads from CDN (needs internet during demo; can be vendored later).

## 13. Current phase and exact next task
**Gate:** the user must run `mvn clean verify`, `mvn spring-boot:run`, `java -jar target/mentify.war` and the browser/MySQL checks in `docs/testing/PHASE2_VERIFICATION.md` and report results. Fix any failures first and log them.
**Then Phase 3 – Authentication & Security:** add dependencies (section 9); `JwtService` (HS256, secret from `JWT_SECRET`, min 32 bytes enforced at startup), `JwtAuthenticationFilter` (cookie → SecurityContext), `CustomUserDetailsService`, `SecurityConfig`
(stateless, CSRF for forms, FORWARD/ERROR permitted, public: `/`, `/login`, `/register`, static, swagger; `/admin/**` ADMIN; `/mentor/**` MENTOR; `/mentee/**` MENTEE), BCrypt `PasswordEncoder`, `AuthService` (register MENTEE or MENTOR only – role is never taken from a free-form body field; email uniqueness; validation),
`AuthController` (pages: `/login`, `/register`, `/logout`, role-based redirect to dashboards) + REST `/api/auth/*` documented in Swagger, login/register JSP pages, Login/Register links in navbar/landing, role-aware navbar (`sec:` tags), authentication entry point + access-denied handler (JSON for /api, error page/redirect otherwise), optional admin seeding from env, minimal placeholder dashboards per role only if needed to prove redirects.
Tests: BCrypt hashing stored (not plain), duplicate email rejected, role escalation attempt rejected, cookie flags (HttpOnly, SameSite), protected URLs → 401/403 by role, logout clears cookie, expired/tampered JWT rejected, disabled user cannot log in.
Update all four handover files at the end.
