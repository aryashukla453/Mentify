package com.mentify.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Database-level protection against double booking (MySQL 8 only).
 *
 * MySQL has no partial unique indexes, so a generated column is used:
 *   active_slot = start_at while the booking is REQUESTED or CONFIRMED, otherwise NULL
 *   UNIQUE (mentor_id, active_slot)
 * Two active bookings for the same mentor at the same start time are rejected by the database,
 * while cancelled / rejected / completed bookings (NULL) never block a slot.
 * NULLs are allowed to repeat in a MySQL unique index, which is exactly what we need.
 *
 * This runs after Hibernate has created the "bookings" table and is idempotent.
 * It is disabled in tests (H2 does not support this syntax) via mentify.schema-guard.enabled=false.
 */
@Component
@Order(1)
@ConditionalOnProperty(name = "mentify.schema-guard.enabled", havingValue = "true", matchIfMissing = true)
public class BookingSlotGuard implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BookingSlotGuard.class);

    private final JdbcTemplate jdbcTemplate;

    public BookingSlotGuard(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        try {
            Integer existing = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bookings' "
                            + "AND COLUMN_NAME = 'active_slot'", Integer.class);
            if (existing != null && existing > 0) {
                log.info("Double-booking guard already present on bookings table");
                return;
            }
            jdbcTemplate.execute("ALTER TABLE bookings ADD COLUMN active_slot DATETIME "
                    + "GENERATED ALWAYS AS (CASE WHEN status IN ('REQUESTED','CONFIRMED') "
                    + "THEN start_at ELSE NULL END) STORED");
            jdbcTemplate.execute("ALTER TABLE bookings ADD CONSTRAINT uk_booking_active_slot "
                    + "UNIQUE (mentor_id, active_slot)");
            log.info("Double-booking guard created (bookings.active_slot + uk_booking_active_slot)");
        } catch (DataAccessException ex) {
            log.error("Could not create the double-booking guard. BookingService still checks for "
                    + "conflicts inside a transaction, but the database-level safety net is MISSING: {}",
                    ex.getMessage());
        }
    }
}
