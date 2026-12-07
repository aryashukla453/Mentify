# Mentify

Online mentorship platform connecting students and early-career professionals with experienced mentors.
B.Tech Computer Science & Engineering major project, Acropolis Institute of Technology & Research, Indore.
Migrated and re-architected from the original MentorIQ project (Next.js / Express / MongoDB) into a Java stack,
following the approved synopsis.

> **Status:** Phase 3 of 11 (authentication & security) – code written, **build not yet verified**. Phase 2 (foundation) was verified by the owner.
> See `PROJECT_HANDOFF.md` section 11 for exact status and `docs/testing/PHASE3_VERIFICATION.md` for how to verify.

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
| Mentor / mentee profiles, skill & career assessment | Phase 4 – pending |
| Mentor discovery, search, filters, weighted matching with explanations | Phase 5 – pending |
| Connections, availability, booking, reminders | Phase 6 – pending |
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
19 tables (15 entities + 4 join/collection tables). Full diagram and constraints: `docs/database/ER_DIAGRAM.md`.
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

## Security summary (Phase 3)
Passwords are BCrypt-hashed. Login issues a JWT (HS256) stored in an `HttpOnly`, `SameSite=Lax` cookie (`Secure` on HTTPS); there is no HTTP session.
CSRF protection is on for all form posts. URL access is role-based: `/mentee/**`, `/mentor/**`, `/admin/**`. Only MENTEE and MENTOR can self-register; ADMIN is seeded from environment variables only.
REST errors are JSON (401/403); page errors use the redirect to /login or `error.jsp`.

## Screenshots
Added in Phase 10 (`docs/screenshots/`).

## Academic note
Original project: https://github.com/piyushpawar29/MentorIQ (kept as a reference; not modified).
The approved synopsis takes priority over the original repository wherever they differ.
