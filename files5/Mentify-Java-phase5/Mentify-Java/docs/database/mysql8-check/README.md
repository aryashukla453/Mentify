# MySQL 8 checks (executed by the assistant in its sandbox on MySQL 8.0.46, port 3307)
These scripts check SQL behaviour independently of Hibernate. The tables are written by hand from the entity mappings;
Hibernate's real generated DDL was not seen by the assistant (the owner's `mvn spring-boot:run` is the check for that).

## Phase 4 (`01`, `02`, `../phase4-migration.sql`)
Migration applies cleanly; default search/sort, name search, literal `%` and `_` (`ESCAPE '!'`), skill filter via EXISTS (no duplicates, correct count),
category + minimum-years filter, availability filter and the unique `mentor_profiles.user_id` constraint behaved as intended.

## Phase 5 (`03`, `04`, `05`) - no schema change in Phase 5 (existing tables are reused)
`03` creates hand-written connection/booking tables plus the exact `BookingSlotGuard` ALTER statements; `04` runs the constraint and overlap checks (use `mysql --force`, errors are expected).
Observed: duplicate (mentor, mentee) pair rejected (1062); re-opening a rejected request is an UPDATE of the same row; a second active booking with the same start is rejected by the guard (1062);
a cancelled booking frees the slot; re-activating it while another active booking exists is rejected (1062); the overlap query counts partial overlaps as conflicts and touching intervals as free.

**Race test (`05-booking-race.sh "REPEATABLE READ"` / `"READ COMMITTED"`):** two sessions book partially overlapping times for the same mentor
(10:00-11:00 and 10:30-11:30: different start, so the guard cannot help) after locking the mentor row.
REPEATABLE READ (MySQL default): BOTH bookings were saved (the second snapshot predated the first commit). READ COMMITTED: the second was refused.
Consequence: `BookingServiceImpl.request` is annotated `@Transactional(isolation = READ_COMMITTED)`.
This cannot be reproduced by the H2 unit/integration tests (single-threaded) and the Spring/Hibernate path of the fix has not been run by the assistant.
