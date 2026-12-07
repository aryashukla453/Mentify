# Mentify

Online mentorship platform connecting students and early-career professionals with experienced mentors.
B.Tech Computer Science & Engineering major project, Acropolis Institute of Technology & Research, Indore.
Migrated and re-architected from the original MentorIQ project (Next.js / Express / MongoDB) into a Java stack,
following the approved synopsis.

> **Status:** Phase 5 of 11 (connections, mentor availability, session booking) - code written, **not yet built or tested by the assistant**. Phases 2-4: the owner reports BUILD SUCCESS with 121 passing tests and a successful local start; the Phase 4 browser/database walkthrough is not yet complete.
> See `PROJECT_HANDOFF.md` section 11 for exact status and `docs/testing/PHASE5_VERIFICATION.md` for how to verify.

## Objectives
- Let students discover and connect with suitable mentors (request-accept flow).
- Recommend mentors with an explainable, database-driven matching score, informed by a skill and career assessment.
- Provide real-time chat, session scheduling with automated reminders, and built-in video sessions.
- Build trust with session-based ratings and reviews.
- Give administrators control over users, sessions, reviews and reference data.

## Features (target scope from the synopsis)
| Feature | Status |
|---|---|
| Project foundation, JSP + Spring Boot 3 WAR, MySQL, entities, error handling | Phase 2 – code complete, awaiting local build verification |
| Authentication (Spring Security + JWT in HttpOnly cookie, BCrypt, roles, login/register pages, role dashboards) | Phase 3 – code complete, awaiting local build verification |
| Mentor / mentee profiles (create, view, edit, own-profile only) | Phase 4 – code complete, awaiting local build verification |
| Mentor discovery (name, expertise, skills, experience, availability, paging), mentor details, ranked recommendations (rule-based, not AI) | Phase 4 – code complete, awaiting local build verification |
| Skill & career assessment | pending (later phase) |
| Connection requests (request / accept / reject / withdraw), mentor availability, session booking with overlap prevention, booking history and cancellation | Phase 5 – code complete, awaiting local build verification |
| Notifications and automated reminders | pending (next) |
| Real-time chat (WebSocket / STOMP) | Phase 7 – pending |
| Video sessions (Jitsi Meet, application-level access control) | Phase 8 – pending |
| Reviews and admin dashboard | Phase 9 – pending |
| Complete JSP UI, tests, API docs | Phases 10-11 – pending |

## Technology stack
Java 21 · Spring Boot 3.5.x · Spring MVC · JSP + JSTL (Jakarta) · Bootstrap 5 · MySQL 8 · Spring Data JPA / Hibernate ·
Spring Security + JWT · Spring WebSocket (STOMP) · Jitsi Meet (WebRTC) · Maven (WAR packaging) · JUnit 5 · Mockito · springdoc OpenAPI.

Not used: Node.js, React, MongoDB, Thymeleaf, payment gateways (no pricing anywhere in the product).

## Architecture
Modular monolith, layered: **JSP view → Spring MVC controller → service → repository → MySQL**.
- `controller.page` returns JSP views; `controller.api` exposes REST endpoints (`/api/**`).
- Business rules and transactions live in `service`; controllers contain no business logic.
- One authentication strategy: JWT in an HttpOnly cookie for both JSP pages and REST (from Phase 3).
- `matching` package holds a `MatchingEngine` interface so an ML model can replace the weighted scorer later.
- Details: `docs/architecture/PHASE1_ANALYSIS.md`, `docs/database/ER_DIAGRAM.md`.

```
com.mentify
 ├─ config  controller(page, api)  service(impl)  repository  entity(enums)
 ├─ dto  mapper  security  exception  validation
 └─ matching  notification  websocket  util
```

## Database overview
20 tables (15 entities + 5 join/collection tables). Full diagram and constraints: `docs/database/ER_DIAGRAM.md`.
Schema is created by Hibernate (`ddl-auto=update`) for development; a startup component adds a MySQL generated-column
unique index that prevents double-booking at database level.

## Prerequisites
- JDK 21, Maven 3.9+, MySQL 8, Git
- IntelliJ IDEA and MySQL Workbench (recommended)

## Setup
1. **Database:** run `docs/database/init-database.sql` in MySQL Workbench (creates the `mentify` database).
2. **Configuration:** copy `.env.example` to `.env` in the project root and set `DB_PASSWORD` and **`JWT_SECRET` (32+ characters, required)**; set `DB_URL` if MySQL is not on port 3306 (e.g. 3307). Optionally set `MENTIFY_ADMIN_EMAIL` / `MENTIFY_ADMIN_PASSWORD` to create the first admin.
   `.env` is git-ignored. Environment variables of the same names work too (e.g. in an IntelliJ run configuration).
3. **Build and test:** `mvn clean verify` (tests use in-memory H2, MySQL is not needed for them).
4. **Run:** `mvn spring-boot:run`, or `mvn clean package` then `java -jar target/mentify.war`.
   The executable WAR runs on embedded Tomcat with JSP support. (A plain JAR would not serve JSP, which is why WAR is used.)
5. Open http://localhost:8080/ – Swagger UI at http://localhost:8080/swagger-ui.html.

In IntelliJ: open the folder as a Maven project, set the JDK to 21, and run `MentifyApplication`
with the working directory set to the project root so that `.env` is found.

## Reference data created on first start
Roles (`ROLE_MENTEE`, `ROLE_MENTOR`, `ROLE_ADMIN`), 7 departments, 8 specializations and 25 starter skills.
No user accounts are created automatically; the only exception is the optional admin from `MENTIFY_ADMIN_EMAIL` / `MENTIFY_ADMIN_PASSWORD`.

## API documentation
Swagger / OpenAPI: `/swagger-ui.html` and `/v3/api-docs`. Authentication endpoints (`/api/auth/register|login|logout|me`) exist since Phase 3; more are added per phase.

## Documentation map
| File | Purpose |
|---|---|
| `PROJECT_HANDOFF.md` | Master technical memory: architecture, decisions, status, next task |
| `NEXT_SESSION_PROMPT.md` | Copy-paste prompt to continue in a new conversation |
| `DEVELOPMENT_LOG.md` | Chronological development record |
| `docs/architecture/PHASE1_ANALYSIS.md` | Synopsis analysis, MentorIQ analysis, migration mapping |
| `docs/database/ER_DIAGRAM.md` | Current ER diagram and constraints |
| `docs/testing/PHASE2_VERIFICATION.md` | How Phase 2 was verified |
| `docs/testing/PHASE3_VERIFICATION.md` | How to verify Phase 3 (auth & security) |
| `docs/testing/PHASE4_VERIFICATION.md` | How to verify Phase 4 (profiles, discovery, matching) |
| `docs/database/phase4-migration.sql` | Manual DDL for the Phase 4 schema change (not needed with `DDL_AUTO=update`) |

## Profiles, discovery and matching (Phase 4)
- Mentors: job title, company, biography, qualification, years of experience, area of expertise, department, skills, preferred mode, availability status (accepting new mentees or not).
- Mentees: education level, institution, year, department, career goals, mentorship needs, field where mentorship is needed, skills, interests.
- A user can only create/edit his or her own profile (the id comes from the login, never from the request). Mentors use `/mentor/profile`, mentees `/mentee/profile`.
- Discovery (`/mentee/mentors`): name search, expertise, skills (any), minimum years, availability, sorting, 9 per page. Recommendations (`/mentee/recommendations`).
- **Matching is a rule-based weighted score, not AI or machine learning.** Criteria and default weights: skill similarity 35, interest similarity 30, expertise compatibility 20, experience relevance 15
  (`mentify.matching.weight-*` in `application.properties`; they are normalised). If the mentee has not provided an input, that criterion is skipped and the other weights are rescaled to 100.
  Each recommendation shows its reasons and per-criterion points. Details: `PROJECT_HANDOFF.md` section 8.
- REST: `/api/mentor/profile`, `/api/mentee/profile`, `/api/mentee/mentors`, `/api/mentee/recommendations` (see Swagger).

## Connections, availability and session booking (Phase 5)
- A mentee requests mentorship from a mentor's detail page; the mentor accepts or rejects it under **Requests**; the mentee can withdraw a pending request. Statuses: PENDING, ACCEPTED, REJECTED, WITHDRAWN. Only one request per mentor/mentee pair exists at a time (a rejected or withdrawn one can be re-opened).
- Mentors define weekly availability windows (day, time range, slot length 30/45/60/90 minutes) under **Availability**; mentees see the free slots of the next 14 days.
- After acceptance a mentee requests a session (slot, duration, topic). Rules: date/time/duration validation, inside the mentor's availability, no overlap with the mentor's or the mentee's other sessions. The mentor confirms or rejects; either party can cancel before the start; the mentor marks it completed after it ended.
- Double-booking protection: transaction with a mentor-row lock (READ COMMITTED) plus the MySQL `BookingSlotGuard` unique index. Details and limitations: `PROJECT_HANDOFF.md`.
- Settings: `mentify.booking.*` in `application.properties`. REST endpoints are listed in Swagger ("Connections", "Availability", "Bookings").

## Security summary (Phase 3)
Passwords are BCrypt-hashed. Login issues a JWT (HS256) stored in an `HttpOnly`, `SameSite=Lax` cookie (`Secure` on HTTPS); there is no HTTP session.
CSRF protection is on for all form posts. URL access is role-based: `/mentee/**`, `/mentor/**`, `/admin/**`. Only MENTEE and MENTOR can self-register; ADMIN is seeded from environment variables only.
REST errors are JSON (401/403); page errors use the redirect to /login or `error.jsp`.

## Screenshots
Added in Phase 10 (`docs/screenshots/`).

## Academic note
Original project: https://github.com/piyushpawar29/MentorIQ (kept as a reference; not modified).
The approved synopsis takes priority over the original repository wherever they differ.
