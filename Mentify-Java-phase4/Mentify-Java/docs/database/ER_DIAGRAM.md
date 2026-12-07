# Mentify – ER Diagram (as implemented in Phase 2)

This is the schema produced by the JPA entities in `com.mentify.entity`. It refines the Phase 1 design:
connections, bookings, messages and reviews reference **users** (the authenticated principal), availability
references the **mentor profile**, and the mentee **career assessment** is a first-class entity used by matching.

```mermaid
erDiagram
    ROLES ||--o{ USERS : has
    USERS ||--o| MENTOR_PROFILES : "is"
    USERS ||--o| MENTEE_PROFILES : "is"
    DEPARTMENTS ||--o{ MENTOR_PROFILES : classifies
    DEPARTMENTS ||--o{ MENTEE_PROFILES : classifies
    CATEGORIES ||--o{ MENTOR_PROFILES : specializes
    CATEGORIES ||--o{ CAREER_ASSESSMENTS : "target field"
    SKILLS }o--o{ MENTOR_PROFILES : "mentor_skills"
    SKILLS }o--o{ MENTEE_PROFILES : "mentee_interests"
    SKILLS }o--o{ MENTEE_PROFILES : "mentee_skills (Phase 4)"
    CATEGORIES ||--o{ MENTEE_PROFILES : "target field (Phase 4)"
    SKILLS }o--o{ CAREER_ASSESSMENTS : "assessment_target_skills"
    MENTEE_PROFILES ||--o| CAREER_ASSESSMENTS : takes
    CAREER_ASSESSMENTS ||--o{ ASSESSMENT_PREFERRED_DAYS : "preferred days"
    MENTOR_PROFILES ||--o{ AVAILABILITY : defines
    USERS ||--o{ MENTORSHIP_CONNECTIONS : "mentor_id / mentee_id"
    MENTORSHIP_CONNECTIONS ||--o| CONVERSATIONS : opens
    MENTORSHIP_CONNECTIONS ||--o{ BOOKINGS : enables
    CONVERSATIONS ||--o{ MESSAGES : contains
    USERS ||--o{ MESSAGES : sends
    BOOKINGS ||--o| REVIEWS : "reviewed by"
    USERS ||--o{ NOTIFICATIONS : receives

    USERS { bigint id PK
            varchar email UK
            varchar password_hash
            varchar full_name
            bigint role_id FK
            boolean enabled
            datetime created_at }
    MENTOR_PROFILES { bigint id PK
            bigint user_id FK_UK
            varchar job_title
            varchar company
            varchar bio
            varchar qualification
            int years_experience
            bigint department_id FK
            bigint category_id FK
            decimal avg_rating
            int review_count
            varchar preferred_communication
            boolean accepting_requests }
    MENTEE_PROFILES { bigint id PK
            bigint user_id FK_UK
            bigint department_id FK
            varchar education_level
            int year_of_study
            varchar career_goals
            varchar preferred_communication }
    CAREER_ASSESSMENTS { bigint id PK
            bigint mentee_profile_id FK_UK
            bigint target_category_id FK
            varchar career_goal
            varchar current_level
            varchar preferred_time_band
            datetime completed_at }
    AVAILABILITY { bigint id PK
            bigint mentor_profile_id FK
            varchar day_of_week
            time start_time
            time end_time
            int slot_minutes
            boolean active }
    MENTORSHIP_CONNECTIONS { bigint id PK
            bigint mentor_id FK
            bigint mentee_id FK
            varchar status
            varchar intro_message
            datetime responded_at }
    BOOKINGS { bigint id PK
            bigint connection_id FK
            bigint mentor_id FK
            bigint mentee_id FK
            datetime start_at
            datetime end_at
            varchar status
            varchar topic
            varchar jitsi_room_id UK
            boolean reminder_24h_sent
            boolean reminder_15m_sent
            datetime active_slot "generated, MySQL guard" }
    CONVERSATIONS { bigint id PK
            bigint connection_id FK_UK }
    MESSAGES { bigint id PK
            bigint conversation_id FK
            bigint sender_id FK
            varchar content
            datetime created_at
            datetime read_at }
    REVIEWS { bigint id PK
            bigint booking_id FK_UK
            bigint mentor_id FK
            bigint mentee_id FK
            int rating "CHECK 1..5"
            varchar comment }
    NOTIFICATIONS { bigint id PK
            bigint user_id FK
            varchar type
            varchar message
            varchar link
            boolean is_read }
```

Reference tables: `roles`, `departments`, `categories`, `skills`.
Phase 4 added to `mentee_profiles`: `institution`, `mentorship_needs`, `target_category_id` (FK categories) and the join table `mentee_skills` (20 tables in total).
Join tables: `mentor_skills`, `mentee_interests`, `mentee_skills`, `assessment_target_skills`, `assessment_preferred_days`.

## Constraints and indexes

| Constraint | Purpose |
|---|---|
| `users.email` unique | one account per email |
| `mentor_profiles.user_id`, `mentee_profiles.user_id` unique | one profile per user |
| `career_assessments.mentee_profile_id` unique | one assessment per mentee (retake replaces) |
| `mentorship_connections` unique (`mentor_id`,`mentee_id`) | one connection row per pair |
| `conversations.connection_id` unique | one chat thread per connection |
| `bookings.jitsi_room_id` unique | room names never collide |
| `bookings` unique (`mentor_id`,`active_slot`) | database-level double-booking guard (added by `BookingSlotGuard`, MySQL only) |
| `reviews.booking_id` unique | at most one review per session |
| `reviews` CHECK `rating BETWEEN 1 AND 5` | valid ratings |
| indexes: `bookings(mentor_id,start_at)`, `bookings(mentee_id,start_at)`, `bookings(status,start_at)`, `messages(conversation_id,created_at)`, `notifications(user_id,is_read)` | query performance |

`active_slot = start_at` while the booking is `REQUESTED` or `CONFIRMED`, otherwise `NULL`. MySQL allows repeated NULLs in a
unique index, so cancelled, rejected and completed bookings never block a slot.
