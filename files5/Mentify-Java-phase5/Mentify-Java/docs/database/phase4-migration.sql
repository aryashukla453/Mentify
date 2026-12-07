-- Phase 4 schema changes (MySQL 8).
-- NOT needed with the default DDL_AUTO=update: Hibernate adds these columns/table on startup.
-- Use this script only if you run with DDL_AUTO=validate/none or want to apply the change by hand.
-- (Written by hand, not yet executed against a real MySQL server.)

ALTER TABLE mentee_profiles
    ADD COLUMN institution        VARCHAR(150)  NULL,
    ADD COLUMN mentorship_needs   VARCHAR(1000) NULL,
    ADD COLUMN target_category_id BIGINT        NULL,
    ADD CONSTRAINT fk_mentee_target_category FOREIGN KEY (target_category_id) REFERENCES categories (id);

CREATE TABLE IF NOT EXISTS mentee_skills (
    mentee_profile_id BIGINT NOT NULL,
    skill_id          BIGINT NOT NULL,
    PRIMARY KEY (mentee_profile_id, skill_id),
    CONSTRAINT fk_mentee_skills_profile FOREIGN KEY (mentee_profile_id) REFERENCES mentee_profiles (id),
    CONSTRAINT fk_mentee_skills_skill   FOREIGN KEY (skill_id)          REFERENCES skills (id)
);
