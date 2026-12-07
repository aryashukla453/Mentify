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
