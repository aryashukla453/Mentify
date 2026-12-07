# Phase 4 verification (Mentor/Mentee profiles, discovery, matching)

## QUICK PATH FOR THE OWNER (Windows) - do these in order and report each result
**Stop the running application first** (a running `target\mentify.war` locks files and makes `mvn clean` fail).
1. **Build + all tests (one command):** from `C:\Projects\Mentify-Java`
   `powershell -ExecutionPolicy Bypass -File scripts\verify-phase4.ps1`
   (or manually: `mvn clean verify 2>&1 | Tee-Object build.log`). The script writes `verify-summary.txt`; paste it.
   - **Pass looks like:** `Tests run: <about 121>, Failures: 0, Errors: 0, Skipped: 0`, then `BUILD SUCCESS`, and `target\mentify.war` exists.
   - **`COMPILATION ERROR`:** a source/test file does not compile; the line `[ERROR] /path/File.java:[line,col] message` names it. Paste those lines.
   - **`Tests run: ..., Failures: N`:** a test assertion failed; the summary lists the report files. Paste the matching `target\surefire-reports\<Class>.txt` (first 40 lines of each failure).
   - **`Errors: N` with `ApplicationContext failure threshold` / `UnsatisfiedDependency`:** a Spring wiring problem; paste the first `Caused by:` lines.
   - Failures in classes named `*Auth*`, `*Jwt*`, `*Exception*`, `HomeControllerTest`, `DataInitializerTest`, `EntityRelationshipTest` are Phase 2/3 regressions; classes named `*Profile*`, `*Discovery*`, `*Matching*`, `*MentorSpecifications*`, `WeightedScoring*` are Phase 4.
2. **Start the app:** `mvn spring-boot:run` (project root, so `.env` is found). Pass = log line `Started MentifyApplication`, no `ERROR`, and one of
   `Admin account created for ...` / `Admin seeding skipped ...`. Open http://localhost:8080/ . Note whether you use MySQL (port 3307) or not.
3. **Database (MySQL 8, port 3307):** `mysql -P 3307 -u root -p mentify -e "SHOW TABLES; DESCRIBE mentee_profiles; SELECT COUNT(*) FROM skills;"`
   Pass = 20 tables incl. `mentee_skills`; `mentee_profiles` has `institution`, `mentorship_needs`, `target_category_id`; skills count 25.
4. **Browser walkthrough:** the table in section 2 below (steps 1-11). Minimum to report: 2 (validation), 3 (save), 4 (availability switch), 7 (search/filters), 9 (recommendations), 11 (403 pages).
5. **Report back** as: build summary (step 1), startup result (2), table list (3), and PASS/FAIL per browser step with the error text/screenshot for any FAIL.

**Phase 4 counts as verified only when:** step 1 is BUILD SUCCESS with 0 failures/errors, step 2 starts cleanly, step 3 matches, and browser steps 2,3,4,7,9,11 pass.


## What has actually been verified (honest status)
| Check | Result |
|---|---|
| JDK parser (syntax) check of all 128 `.java` files | passed, 0 errors |
| Real `javac` compile of the matching package (engine, records, weights) against stubbed Spring annotations, plus a numeric harness reproducing the expectations of `WeightedScoringEngineTest` | passed (all expected percentages and rankings matched) |
| `mvn clean verify` (full compile, all tests, WAR) | **NOT RUN** - authoring sandbox has no Maven/Maven Central |
| JSP rendering, MySQL DDL, browser behaviour | **NOT RUN** |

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
