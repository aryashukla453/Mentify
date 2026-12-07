CREATE DATABASE mentify CHARACTER SET utf8mb4; USE mentify;
CREATE TABLE users (id BIGINT AUTO_INCREMENT PRIMARY KEY, email VARCHAR(150) NOT NULL UNIQUE, full_name VARCHAR(100)) ENGINE=InnoDB;
CREATE TABLE mentorship_connections (id BIGINT AUTO_INCREMENT PRIMARY KEY, created_at DATETIME NOT NULL, mentor_id BIGINT NOT NULL, mentee_id BIGINT NOT NULL,
  status VARCHAR(15) NOT NULL, intro_message VARCHAR(500), responded_at DATETIME,
  CONSTRAINT uk_connection_pair UNIQUE (mentor_id, mentee_id), FOREIGN KEY (mentor_id) REFERENCES users(id), FOREIGN KEY (mentee_id) REFERENCES users(id)) ENGINE=InnoDB;
CREATE TABLE bookings (id BIGINT AUTO_INCREMENT PRIMARY KEY, created_at DATETIME NOT NULL, connection_id BIGINT NOT NULL, mentor_id BIGINT NOT NULL, mentee_id BIGINT NOT NULL,
  start_at DATETIME NOT NULL, end_at DATETIME NOT NULL, status VARCHAR(15) NOT NULL, topic VARCHAR(200), jitsi_room_id VARCHAR(64) NOT NULL,
  reminder_24h_sent BIT NOT NULL, reminder_15m_sent BIT NOT NULL, CONSTRAINT uk_booking_room UNIQUE (jitsi_room_id),
  FOREIGN KEY (connection_id) REFERENCES mentorship_connections(id), FOREIGN KEY (mentor_id) REFERENCES users(id), FOREIGN KEY (mentee_id) REFERENCES users(id)) ENGINE=InnoDB;
-- exactly the statements of BookingSlotGuard
ALTER TABLE bookings ADD COLUMN active_slot DATETIME GENERATED ALWAYS AS (CASE WHEN status IN ('REQUESTED','CONFIRMED') THEN start_at ELSE NULL END) STORED;
ALTER TABLE bookings ADD CONSTRAINT uk_booking_active_slot UNIQUE (mentor_id, active_slot);
INSERT INTO users(email,full_name) VALUES ('mentor@x','Mia'),('s1@x','Sam'),('s2@x','Sue');
