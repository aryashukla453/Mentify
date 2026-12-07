-- Mentify: one-time database setup for local development (MySQL 8).
-- Run in MySQL Workbench as an administrator. Tables are then created by Hibernate on first start
-- (spring.jpa.hibernate.ddl-auto=update) and the double-booking guard is added by BookingSlotGuard.

CREATE DATABASE IF NOT EXISTS mentify
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

-- Optional: a dedicated application user instead of root. Choose your own strong password
-- and put the same value in DB_PASSWORD in your .env file. Do not commit real passwords.
-- CREATE USER 'mentify_app'@'localhost' IDENTIFIED BY '<choose-a-strong-password>';
-- GRANT ALL PRIVILEGES ON mentify.* TO 'mentify_app'@'localhost';
-- FLUSH PRIVILEGES;
