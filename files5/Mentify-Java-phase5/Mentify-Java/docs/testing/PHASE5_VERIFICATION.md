# Phase 5 verification (connections, availability, session booking)

## What has actually been verified (honest status)
| Check | Result |
|---|---|
| JDK parser check of all 159 `.java` files | passed, 0 syntax errors; no unused imports |
| Real `javac` compile of `com.mentify.scheduling` (pure time/slot rules) + harness with 28 checks (same cases as `SlotRulesTest`) | passed |
| `mvn clean verify` for Phase 5 (full compile, 57 new tests + the 121 existing) | **NOT RUN** (assistant's sandbox cannot reach Maven Central) |
| Application startup / JSP rendering / browser flow | **NOT RUN** |
| MySQL 8.0.46 (hand-written tables + the exact `BookingSlotGuard` statements): unique request pair, request re-open, guard rejects same-start double booking, cancel frees slot, overlap query (touching = free), and a **two-session race test** | passed; the race test found a real flaw under REPEATABLE READ (fixed with READ_COMMITTED) - see `docs/database/mysql8-check/README.md` |
Phase 5 needs **no schema change** (it reuses `mentorship_connections`, `availability`, `bookings`, `users`).

## 1. Build (Windows, project root, application stopped)
`powershell -ExecutionPolicy Bypass -File scripts\verify-phase4.ps1` (the script runs `mvn clean verify`; it is not phase specific) and paste `verify-summary.txt`.
Expected: `Tests run: 178` (121 existing + 57 new), `Failures: 0, Errors: 0`, BUILD SUCCESS, `target\mentify.war`.
New classes: `SlotRulesTest` (12), `ConnectionServiceIntegrationTest` (9), `AvailabilityAndBookingIntegrationTest` (18), `SchedulingPagesIntegrationTest` (11), `SchedulingApiIntegrationTest` (7).
Most likely first-build problems: JSON/MockMvc assertions in the API test; `@DateTimeFormat` binding of `startAt`/`HH:mm`; the detached-proxy `Booking` created directly in two service tests;
the `isolation = READ_COMMITTED` attribute with the JPA transaction manager (supported by Spring's Hibernate dialect; if startup/transactions complain, report the exact message).

## 2. Startup check on your MySQL (this verifies the guard on a real schema)
`mvn spring-boot:run`, then in MySQL: `SHOW CREATE TABLE bookings\G`
Pass = column `active_slot` (generated, stored) and `UNIQUE KEY uk_booking_active_slot (mentor_id, active_slot)` exist; startup log says `Double-booking guard created` or `already present`
(if it says `Could not create the double-booking guard`, paste that line).

## 3. Browser walkthrough (use two browsers or one normal + one private window)
Prepare: Mentor A (profile saved) and Mentee S (profile optional). Mentor A: **Availability** -> add TUESDAY 10:00-13:00, 60 min (use a weekday within the next 14 days).
| # | Actor | Step | Expected |
|---|---|---|---|
| 1 | Mentor | Availability: add an overlapping window (e.g. TUESDAY 12:00-14:00) | Red message "overlaps your existing window" |
| 2 | Mentor | Add window with end before start | Message "End time must be after start time" |
| 3 | Mentee | Find Mentors -> Mentor A -> Request mentorship (with a message) | "Your mentorship request has been sent."; button changes to Request pending / Withdraw |
| 4 | Mentee | Press Request again (reload the form POST or use Requests page) | Only one request exists (Requests page shows 1 PENDING) |
| 5 | Mentee | Open "Book a session" URL directly: `/mentee/mentors/<id>/book` | Redirect back with "You can book sessions once this mentor has accepted" |
| 6 | Mentor | Requests -> Reject; then Mentee re-requests | Status REJECTED, then PENDING again (same row) |
| 7 | Mentor | Requests -> Accept | Status ACCEPTED; mentee sees "Connected" + "Book a session" |
| 8 | Mentee | Book a session: pick a slot, 60 min, topic -> Request session | Redirect to Sessions, status REQUESTED |
| 9 | Mentor | Sessions -> Confirm | CONFIRMED |
| 10 | Second mentee (3rd window) | After step 7 for that mentee too, try the same slot | Slot no longer listed; direct POST gives "no longer available" |
| 11 | Mentee | Cancel the confirmed session | CANCELLED; slot reappears in the list |
| 12 | Either | Try a 90-minute booking that runs past the window end | Message "mentor is not available at this time" |
| 13 | Mentee A vs Mentee B | B opens A's cancel/withdraw URL (copy the form action id) | Error message, nothing changes |
| 14 | Wrong role | Mentee opens `/mentor/availability`; mentor opens `/mentee/bookings` | 403 page |
SQL after the walkthrough: `SELECT id, mentor_id, mentee_id, status FROM mentorship_connections; SELECT id, mentor_id, start_at, end_at, status, active_slot FROM bookings;`
Pass = one connection row per pair; `active_slot` is NULL for cancelled/rejected bookings and equals `start_at` for REQUESTED/CONFIRMED.

## 4. Report back
Build summary, `SHOW CREATE TABLE bookings` result (just the two guard lines), PASS/FAIL per walkthrough step with the error text for any FAIL.
Phase 5 counts as verified only when the build is green, the guard exists in your MySQL, and walkthrough steps 3, 7, 8, 9, 10, 11, 13 pass.
