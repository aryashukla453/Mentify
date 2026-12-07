# MySQL 8 checks (executed in the authoring sandbox, MySQL 8.0.46, port 3307)
These scripts are an independent check of SQL, **not** of Hibernate: the tables in `01-schema-hand-written.sql` were written by hand to mirror the entity
mappings (Hibernate's real generated DDL has never been seen). Run order: `01`, then `../phase4-migration.sql`, then `02`.
Results observed: migration applied cleanly; default search/sort, name search, literal `%` and `_` search (`ESCAPE '!'`), skill filter via EXISTS (no duplicates, correct count),
category + minimum-years filter, availability filter and the unique `mentor_profiles.user_id` constraint all behaved as intended.
The Phase 2 `BookingSlotGuard` statements (generated column `active_slot` + `UNIQUE(mentor_id, active_slot)`) were also executed: duplicate CANCELLED rows are allowed, a second active booking is rejected (error 1062).
