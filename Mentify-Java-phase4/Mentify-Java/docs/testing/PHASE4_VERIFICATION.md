# Phase 4 verification (Mentor/Mentee profiles, discovery, matching)

## What has actually been verified (honest status)
| Check | Result |
|---|---|
| JDK parser (syntax) check of all 128 `.java` files | passed, 0 errors |
| Real `javac` compile of the matching package (engine, records, weights) against stubbed Spring annotations, plus a numeric harness reproducing the expectations of `WeightedScoringEngineTest` | passed (all expected percentages and rankings matched) |
| `mvn clean verify` (full compile, all tests, WAR) | **NOT RUN** - the sandbox cannot reach Maven Central or any mirror (re-checked; only GitHub, PyPI, npm, Ubuntu apt are reachable) |
| Application startup | **NOT RUN** (needs the Spring/Hibernate dependencies) |
| Accessor cross-check: every entity getter/setter/constructor used by the new mappers/services/tests exists with a compatible type; defaults non-null; seeded names used by tests exist in `DataInitializer` | passed (manual/scripted review) |
| MySQL 8.0.46 real server: Phase 4 migration, discovery SQL shapes (sorting, paging count, name search with literal `%`/`_`, skill EXISTS filter, category/min-years/availability filters, unique profile per user) and the Phase 2 double-booking guard SQL | passed - see `docs/database/mysql8-check/` (hand-written schema, **not** Hibernate-generated DDL) |
| JSP rendering, Hibernate-generated MySQL DDL, browser behaviour | **NOT RUN** |

**Phase 3 baseline caveat:** the owner reported Phase 3 passed with 25 tests. The Phase 3 code this work was built on (my earlier delivery) contains about 43 test methods,
so the owner's local copy may differ (local fixes). If your local Phase 3 differs from the earlier ZIP, merge carefully or send the current ZIP.
Files changed that also exist in Phase 3: `security/AuthenticatedUser`, `controller/page/DashboardController`, `config/MentifyProperties`, `fragments/navbar.jsp`,
`mentor|mentee/dashboard.jsp`, `entity/MenteeProfile`, `repository/{Category,Department,MentorProfile}Repository`, `application.properties`, `AdminSeederTest`, `mentify.css`.

## 1. Build
```
cd C:\Projects\Mentify-Java
mvn clean verify
```
Expected: BUILD SUCCESS, WAR in `target/mentify.war`. New test classes (57 test methods):
`WeightedScoringEngineTest` (14), `MentorSpecificationsTest` (10), `ProfileServicesIntegrationTest` (8), `DiscoveryAndRecommendationIntegrationTest` (7),
`ProfilePagesIntegrationTest` (13), `ProfileApiIntegrationTest` (5). Paste the `Tests run:` summary and any failure.

Most likely first-build problems: (1) generics in `MentorSpecifications` (JPA Criteria); (2) Jackson/MockMvc details in the API tests;
(3) `@ModelAttribute` binding of `MentorSearchCriteria` errors (API test expects 400 for `minYears=-1`); (4) H2 `LIKE ... ESCAPE '!'`.

## 2. Run and manual checks (`mvn spring-boot:run`, http://localhost:8080)
Hibernate (`DDL_AUTO=update`) creates the new columns and `mentee_skills` automatically. `docs/database/phase4-migration.sql` is only for manual setups.
| # | Step | Expected |
|---|---|---|
| 1 | Register a Mentor, log in, open Dashboard | "Create profile" card |
| 2 | Submit the edit form empty | Inline errors (job title, company, years, expertise, skills) |
| 3 | Fill and save | Redirect to profile view with "Your profile has been saved." |
| 4 | Edit, untick "available for new mentees", save | Badge "Not accepting new mentees" |
| 5 | Register a 2nd Mentor with other skills/field (use a private window) | Second profile |
| 6 | Register a Mentee, create profile (skills, interests, target field) | Profile view with completeness % |
| 7 | Mentee: "Find Mentors" - search by name, filter by field/skills/min years, switch availability to Everyone | Results change; pagination appears with more than 9 mentors |
| 8 | Open a mentor card | Details page; unavailable mentor shows grey badge |
| 9 | Mentee: "Recommended" | Ranked cards with percentage, reasons, "How was this scored?" breakdown |
| 10 | Mentee without skills/interests/field/department | Prompt to complete the profile instead of results |
| 11 | As mentee open `/mentor/profile`; as mentor open `/mentee/mentors` | 403 page |
| 12 | `SELECT * FROM mentee_skills; DESCRIBE mentee_profiles;` | New table/columns present |
| 13 | Swagger | Groups "Mentor profile", "Mentee profile", "Mentor discovery" |
