# Phase 2 – Verification checklist

Phase 2 code was written in an environment without Maven or Maven Central access, so the **only checks performed there**
were: JDK parser syntax check of all 70 Java files (0 errors) and XML well-formedness of `pom.xml`.
Everything below must be run on your machine. Paste the output of steps 1-3 into the next conversation.

## Prerequisites
Java 21 (`java -version`), Maven 3.9+ (`mvn -v`), MySQL 8 running, `.env` created from `.env.example`.

## 1. Build and automated tests (no MySQL needed - tests use in-memory H2)
```
mvn clean verify
```
Expected: `BUILD SUCCESS`. Test classes: `MentifyApplicationTests`, `HomeControllerTest`, `ExceptionHandlingTest`,
`DataInitializerTest`, `EntityRelationshipTest`.

## 2. WAR packaging
```
mvn clean package -DskipTests
ls -l target/mentify.war
```

## 3. Start against MySQL
```
mvn spring-boot:run
```
Expected log lines: Hibernate creating tables, `Double-booking guard created (bookings.active_slot + uk_booking_active_slot)`
on the first run (`already present` afterwards), then `Reference data ready: 3 roles, 7 departments, 8 categories, 25 skills`.
Also run the packaged WAR: `java -jar target/mentify.war` (this proves JSP works in the executable WAR).

## 4. Browser checks
| URL | Expected |
|---|---|
| http://localhost:8080/ | Blue landing page with five feature cards, Bootstrap styling loaded |
| http://localhost:8080/swagger-ui.html | Swagger UI loads |
| http://localhost:8080/does-not-exist | Mentify `error.jsp` page with 404 (not the whitelabel page) |

## 5. MySQL checks (MySQL Workbench)
```sql
USE mentify;
SHOW TABLES;                       -- 19 tables expected (15 entities + 4 join/collection tables)
SELECT * FROM roles;               -- ROLE_MENTEE, ROLE_MENTOR, ROLE_ADMIN
SHOW CREATE TABLE bookings;        -- must contain active_slot ... GENERATED ALWAYS AS ... and uk_booking_active_slot
SHOW CREATE TABLE bookings;        -- the status column must be varchar(15), not a native ENUM
```
Double-booking guard test (replace ids with real rows; needs two users, one connection):
```sql
INSERT INTO bookings (created_at, connection_id, mentor_id, mentee_id, start_at, end_at, status, jitsi_room_id, reminder_24h_sent, reminder_15m_sent)
VALUES (NOW(), 1, 1, 2, '2030-01-07 10:00:00', '2030-01-07 11:00:00', 'CONFIRMED', 'room-a', 0, 0);
-- Same mentor, same start, still active  -> MUST FAIL with Duplicate entry
INSERT INTO bookings (created_at, connection_id, mentor_id, mentee_id, start_at, end_at, status, jitsi_room_id, reminder_24h_sent, reminder_15m_sent)
VALUES (NOW(), 1, 1, 2, '2030-01-07 10:00:00', '2030-01-07 11:00:00', 'REQUESTED', 'room-b', 0, 0);
-- After cancelling the first, the second insert MUST succeed
UPDATE bookings SET status = 'CANCELLED' WHERE jitsi_room_id = 'room-a';
INSERT INTO bookings (created_at, connection_id, mentor_id, mentee_id, start_at, end_at, status, jitsi_room_id, reminder_24h_sent, reminder_15m_sent)
VALUES (NOW(), 1, 1, 2, '2030-01-07 10:00:00', '2030-01-07 11:00:00', 'REQUESTED', 'room-b', 0, 0);
```
