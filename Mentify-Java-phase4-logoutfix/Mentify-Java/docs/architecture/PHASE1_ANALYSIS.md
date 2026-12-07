# Mentify – Phase 1 Analysis (for approval)

Status: **analysis only, no implementation code written.**
Sources: Synopsis Presentation.pdf (read fully, 19 slides) and the MentorIQ repository (cloned and read, commit on `main`, 23 commits).

**Inspection coverage (honest scope)**
- Fully read: all backend models, routes, `server.js`, auth middleware, and the auth / sessions / mentors controllers, plus most of the mentees / messages / reviews controllers, `seed.js`, `.env.example`, `docker-compose.yml`, `package.json`.
- Only spot-checked: the Next.js frontend (file inventory, `booking-calendar.tsx`, `use-socket.ts`, landing page, one API proxy route).
- Not opened: `backend/config/config.env` (it is tracked in the repo), `SETUP.md`, `api_testing_guide.md`, most `.tsx` page components.

---

## 1. Synopsis requirement analysis

| ID | Requirement (slide) | Notes |
|---|---|---|
| FR1 | Registration, login, personalised dashboards (9) | Mentor + Mentee roles in synopsis |
| FR2 | Discover/connect by expertise, interests, availability (9) | Request-accept flow (5) |
| FR3 | Real-time chat (9) | |
| FR4 | Profile management: skills, experience, interests (9) | |
| FR5 | Session requests based on mentor availability (9) | |
| FR6 | Search + filter by field, skills, availability (9) | |
| KF1 | Matchmaking: interests, field, experience (12) | |
| KF2 | Chat (12) | |
| KF3 | Scheduling with built-in calendar + automated reminders (12) | |
| KF4 | Built-in video calling, "no third-party app needed" (12) | |
| KF5 | Ratings and reviews (12) | |
| NFR1 | Performance under many concurrent users (10) | |
| NFR2 | Horizontal scalability (10) | |
| NFR3 | Responsive: mobile, tablet, desktop (10) | |
| NFR4 | Passwords and personal data encrypted at rest and in transit (10) | |
| ARCH | JSP + Spring MVC → Spring Boot REST controllers → Calendar Booking / Service Layer / Matching → MySQL (13) | Diagram also shows "Mentee Assessment (Skill & Career Test)" |
| UI | Login/Register, Mentee Dashboard, Mentor Dashboard, Booking Page, Profile Page (14) | |

## 2. Existing repository analysis (MentorIQ)

**Actual stack:** Next.js + React + Tailwind/shadcn frontend, Node/Express backend, MongoDB/Mongoose, Socket.IO, Docker Compose.
Roughly 2,700 lines of backend JS. The frontend is React and cannot be reused in a JSP application. Only UX ideas (page set, booking-calendar behaviour, chat layout) carry over.
**Consequence: this is a rewrite guided by the original, not a port.**

### Verified defects and gaps in the original (these shape the migration)

| # | Finding (verified in source) | Impact on Mentify |
|---|---|---|
| 1 | `register` takes `role` from the request body and the User enum includes `admin` → anyone can self-register as admin | Role must be server-controlled; ADMIN is never self-registrable |
| 2 | "Connect" instantly pushes the mentor into `mentorsConnected[]`. No request/accept | Synopsis requires request-accept; needs a new entity |
| 3 | Sessions auto-created as `scheduled`: no mentor approval, no availability check, no double-booking check | Full redesign (Feature 3) |
| 4 | `updateSession` does `findByIdAndUpdate(req.params.id, req.body)` → either party can overwrite mentor, mentee, status | Mass-assignment hole; use DTOs |
| 5 | `MentorProfile.availability` is a free-text String, but `booking-calendar.tsx` expects `[{day, slots[]}]` | Availability was never really implemented |
| 6 | Messages: any logged-in user can message any user; Socket.IO has no auth and just relays client payloads to rooms; no Conversation entity | Needs connection-gated chat + authenticated STOMP |
| 7 | Matching: scores clamped to 70–100, with a fake default rating of 4.5 for unrated mentors | Meaningless scores; Master Prompt forbids this |
| 8 | Reviews: the session-completion check was deliberately removed; uniqueness is per (mentor, mentee), not per session | Master Prompt requires completed-session, per-session reviews |
| 9 | Meeting link field exists on Session but is unused. Video appears only as landing-page marketing copy | Video is entirely new work |
| 10 | No reminders, notifications, admin routes, departments. `nodemailer`/`cloudinary` are in package.json, and I did not see them used in the controllers I read | New work |
| 11 | `MentorProfile.role` is populated from `req.body.role` (= `"mentor"`), clearly meant to be a job title | Model as `job_title` |
| 12 | `getMentors` total count ignores filters; the search term goes straight into `new RegExp()` | Use parameterised JPA queries |
| 13 | `.env.example` contains a concrete JWT secret and `config.env` is tracked | Never commit secrets; rotate if the original is reused anywhere |
| 14 | README lists "Availability management" and "Real-time messaging" as features, but the first is a string field and the second is unauthenticated | README overstates; used as a reference only |

## 3. Feature-by-feature migration mapping

| Original feature | Original implementation | Mentify replacement | Change needed? |
|---|---|---|---|
| Register/login | `controllers/auth.js`, bcryptjs, JWT 30d | `AuthController`, `AuthService`, BCrypt, `JwtService`, HttpOnly cookie | Yes: server-side role, shorter expiry, ADMIN not registrable |
| Auth middleware / roles | `middlewares/auth.js` `protect`/`authorize` | `JwtAuthFilter` + `SecurityConfig` + `@PreAuthorize` | Yes |
| Mentor profile | `MentorProfile`, `controllers/mentors.js` | `MentorProfile` entity, `MentorService` | Yes: normalise skills, add qualification, department |
| Mentee profile | `MenteeProfile`, `controllers/mentees.js` | `MenteeProfile`, `MenteeService` | Yes: add department, career goals, interests as relation |
| Mentor search | regex over name/expertise/company/category | `MentorSearchService` + Spring Data `Specification`, pagination | Yes: add filters (field, skill, availability) |
| Recommendations | overlap score, 70–100 clamp | `matching` package, weighted explainable scorer | Yes: rewrite |
| Connect | array push | `MentorshipConnection` (PENDING→ACCEPTED/REJECTED) | Yes |
| Sessions | CRUD on `Session` | `Booking` + `AvailabilityService` + `BookingService` | Yes: rewrite |
| Chat | Socket.IO + REST | Spring WebSocket + STOMP, `Conversation`, `Message` | Yes |
| Reviews | per-mentor unique, avg recalculated | `Review` per completed booking, avg on `MentorProfile` | Yes |
| Seed data | `seed.js` (25 mentors) | `data.sql`/seed runner (dev profile only) | Adapt |
| Docker Compose | Mongo + Node + Next | Optional: MySQL container only | Adapt |
| Video | none | Jitsi integration | New |
| Reminders / notifications | none | `@Scheduled` + `Notification` | New |
| Admin | none | `AdminController` + JSP pages | New |

## 4. Final technology stack (per Master Prompt, unchanged)

Java 21 · Spring Boot 3.x (exact patch pinned in Phase 2 after checking the current 3.x release) · Spring MVC/Web/WebSocket · JSP + JSTL (Jakarta) + Bootstrap 5 · MySQL 8 · Spring Data JPA/Hibernate · Spring Security + JWT (jjwt) + BCrypt · Jitsi Meet IFrame API · Maven · JUnit 5, Mockito, Spring Boot Test · springdoc-openapi.

**JSP + Spring Boot 3 requirements (my plan):**
- WAR packaging, `SpringBootServletInitializer`, JSPs under `src/main/webapp/WEB-INF/jsp/`.
- Dependencies: `tomcat-embed-jasper`, `jakarta.servlet.jsp.jstl-api` and its Glassfish implementation. All must be the `jakarta.*` variants, not the old `javax.*`.
- `spring-boot-starter-tomcat` stays on the classpath for `mvn spring-boot:run` and `java -jar app.war`. The JAR packaging does not serve JSP.
- Spring Security 6 must explicitly permit `FORWARD`/`ERROR` dispatcher types, otherwise controller→JSP forwards return 403.
- The view resolver is configured in `application.properties`. Static assets go in `src/main/webapp` or `static/`.

## 5. Proposed architecture

Modular monolith, layered: JSP view → Spring MVC controller → service → repository → MySQL.
- **Page controllers** return JSP views (`@Controller`). **REST controllers** (`/api/**`, `@RestController`) serve AJAX calls and Swagger.
- **One auth strategy:** JWT issued at login, stored in an `HttpOnly`, `SameSite=Lax` (and `Secure` outside local dev) cookie. The filter reads the cookie for JSP pages and REST calls alike. No server-side HTTP session. Tokens never appear in URLs.
- **CSRF:** enabled for form POSTs using Spring's CSRF token (JSP hidden field and a meta tag for AJAX).
- **WebSocket/STOMP:** the handshake carries the cookie. A `ChannelInterceptor` authenticates on CONNECT and authorises on SUBSCRIBE and SEND (user must belong to the conversation).
- **Matching:** `MatchingEngine` interface with `WeightedScoringEngine` as the current implementation. A future `MlMatchingEngine` can be swapped in.
- **Video:** the booking holds an unguessable `jitsi_room_id`. The video page checks authorisation (participant, CONFIRMED, within join window) before rendering the Jitsi IFrame.
- **Reminders:** `@Scheduled` job scans CONFIRMED bookings, creates `Notification` rows (in-app) at 24h and 15 min before start.

**Matching weights (explainable, total 100):** skills overlap 35 · career interest/category fit 20 · department/domain 15 · mentor experience 10 · availability overlap 10 · preferences (communication, language) 10. Each result returns the percentage plus per-criterion reasons.

## 6. Database entity design

Changes from the Master Prompt's suggested list:
- **Merge `MentorshipSession` and `Booking` into a single `Booking` table.** Two tables would duplicate the same information.
- **`MentorSkill` and `MenteeInterest` are join tables** to `Skill`. Interests reuse the skills vocabulary so matching is a real set comparison.
- **Category is renamed "specialization"** in the UI. `Department` is the academic department.
- `Conversation` is tied one-to-one with an ACCEPTED `MentorshipConnection`, which makes chat authorisation a single check.

```mermaid
erDiagram
    ROLE ||--o{ USERS : has
    USERS ||--o| MENTOR_PROFILE : "is"
    USERS ||--o| MENTEE_PROFILE : "is"
    DEPARTMENT ||--o{ MENTOR_PROFILE : classifies
    DEPARTMENT ||--o{ MENTEE_PROFILE : classifies
    CATEGORY ||--o{ MENTOR_PROFILE : specializes
    SKILL ||--o{ MENTOR_SKILL : ""
    MENTOR_PROFILE ||--o{ MENTOR_SKILL : ""
    SKILL ||--o{ MENTEE_INTEREST : ""
    MENTEE_PROFILE ||--o{ MENTEE_INTEREST : ""
    MENTOR_PROFILE ||--o{ AVAILABILITY : defines
    MENTOR_PROFILE ||--o{ MENTORSHIP_CONNECTION : receives
    MENTEE_PROFILE ||--o{ MENTORSHIP_CONNECTION : sends
    MENTORSHIP_CONNECTION ||--o| CONVERSATION : opens
    MENTORSHIP_CONNECTION ||--o{ BOOKING : enables
    CONVERSATION ||--o{ MESSAGE : contains
    USERS ||--o{ MESSAGE : sends
    BOOKING ||--o| REVIEW : "reviewed by"
    USERS ||--o{ NOTIFICATION : receives

    USERS { bigint id PK
            varchar email UK
            varchar password_hash
            varchar full_name
            bigint role_id FK
            boolean enabled
            datetime created_at }
    MENTOR_PROFILE { bigint id PK
            bigint user_id FK_UK
            varchar job_title
            varchar company
            text bio
            varchar qualification
            int years_experience
            bigint department_id FK
            bigint category_id FK
            decimal avg_rating
            int review_count }
    MENTEE_PROFILE { bigint id PK
            bigint user_id FK_UK
            bigint department_id FK
            varchar education_level
            text career_goals
            varchar preferred_communication }
    AVAILABILITY { bigint id PK
            bigint mentor_id FK
            tinyint day_of_week
            time start_time
            time end_time
            int slot_minutes }
    MENTORSHIP_CONNECTION { bigint id PK
            bigint mentor_id FK
            bigint mentee_id FK
            varchar status
            varchar intro_message
            datetime responded_at }
    BOOKING { bigint id PK
            bigint connection_id FK
            bigint mentor_id FK
            bigint mentee_id FK
            datetime start_at
            datetime end_at
            varchar status
            varchar topic
            varchar jitsi_room_id UK }
    CONVERSATION { bigint id PK
            bigint connection_id FK_UK }
    MESSAGE { bigint id PK
            bigint conversation_id FK
            bigint sender_id FK
            text content
            datetime sent_at
            datetime read_at }
    REVIEW { bigint id PK
            bigint booking_id FK_UK
            tinyint rating
            text comment }
    NOTIFICATION { bigint id PK
            bigint user_id FK
            varchar type
            varchar message
            boolean is_read }
```

Other tables: `role`, `department`, `category`, `skill`, `mentor_skill`, `mentee_interest` (name columns plus keys).

**Double-booking prevention (two layers):**
1. Application: `BookingService.create` is `@Transactional`, locks the mentor's candidate slot row(s) (pessimistic write lock), validates against availability windows and existing active bookings.
2. Database: MySQL has no partial unique indexes, so I'd use a generated column `active_slot = IF(status IN ('REQUESTED','CONFIRMED'), start_at, NULL)` with `UNIQUE(mentor_id, active_slot)`. NULLs don't collide, so cancelled/rejected slots can be rebooked.

Also planned: `CHECK (rating BETWEEN 1 AND 5)`, `UNIQUE(mentor_id, mentee_id)` on connections, indexes on `message(conversation_id, sent_at)` and `booking(mentor_id, start_at)`. DDL ships as versioned scripts (Flyway or plain `schema.sql`, to be agreed in Phase 2).

## 7. Package structure

As in the Master Prompt (`com.mentify.{config,controller,service(+impl),repository,entity,dto,mapper,security,exception,validation,matching,notification,websocket,util}`), plus `controller.page` vs `controller.api` sub-packages to separate JSP controllers from REST controllers.

## 8. UI page structure (`WEB-INF/jsp`)

- `fragments/`: header, navbar, sidebar, footer, alerts, dashboard-card.
- `public/`: landing, about, contact, login, register, mentor-discovery.
- `mentee/`: dashboard, profile, career-assessment, mentors, mentor-detail, recommended, booking, bookings, chat, video, reviews.
- `mentor/`: dashboard, profile, availability, requests, bookings, history, chat, video, reviews.
- `admin/`: dashboard, users, mentors, mentees, sessions, reviews, reports, departments.
- `error/`: 403, 404, 500.

Theme: blue/white, derived from the synopsis colours (steel-blue `#418AB3`-range headers, navy accents from the Acropolis logo).

## 9. Development roadmap

| Phase | Exit criterion (must be demonstrated, not claimed) |
|---|---|
| 2 Foundation | `mvn clean package` succeeds; WAR starts; a test JSP renders; MySQL connects; schema created |
| 3 Auth/Security | register/login/logout work for each role; unauthorised URLs return 401/403; BCrypt verified in DB; tests pass |
| 4 Profiles | both profile types editable; skills/department persisted relationally |
| 5 Discovery + matching | search/filter/pagination; ranked results with explanations; unit tests on scorer |
| 6 Connection + booking + reminders | request→accept; slot booking; concurrent double-book test fails correctly; reminder job test |
| 7 Chat | two browsers exchange messages; history persists; non-participant is rejected |
| 8 Video | two real browsers join one room; third user denied |
| 9 Reviews + admin | one review per completed booking; admin pages role-protected |
| 10 Frontend completion | all pages wired, responsive check |
| 11 Test + docs | test suite, Swagger, README, diagrams (ER, architecture, use-case, DFD) |

## 10. Risks and dependencies

| Risk | Mitigation |
|---|---|
| Build verification in my environment: my sandbox's network allowlist did not include Maven Central, so I may be unable to download dependencies and run `mvn`. I'll check in Phase 2. | If blocked, you run `mvn clean package` locally and paste the output. I will not claim a successful build without evidence |
| JSP + Boot 3 misconfiguration (JAR packaging, javax/jakarta mix, security forwarding) | Section 4 plan; verify startup first in Phase 2 |
| Jitsi: public `meet.jit.si` policies can change, and it cannot enforce our access rules. Only our app-level gate protects the room, unless Jitsi JWT is used (self-hosted or JaaS) | See Decision 2 |
| Real-time features need two browsers to test; I can't do browser testing from here | You run the manual test script I provide and report results |
| In-memory STOMP broker is single-node, which limits horizontal scaling (NFR2) | Document honestly; the DB and JWT are stateless, and a broker relay is the stated scale-out path |
| NFR4 "encrypted at rest": BCrypt covers passwords only | Document HTTPS for transit and MySQL InnoDB encryption as deployment config |
| GitHub: I have no credentials to create or push to `Mentify-Java` | I deliver files; you create the repo and commit |
| Scope: this is a large build | Strict phase gating; handoff files updated at every phase |
| Java 21 + Maven + MySQL 8 must be installed on your machine | Confirm (Decision 6) |
