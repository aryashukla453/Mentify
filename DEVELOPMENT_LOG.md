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
