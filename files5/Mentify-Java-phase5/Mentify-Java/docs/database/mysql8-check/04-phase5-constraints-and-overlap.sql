USE mentify;
INSERT INTO mentorship_connections(created_at,mentor_id,mentee_id,status) VALUES (NOW(),1,2,'PENDING');
SELECT '1) duplicate (mentor,mentee) pair must fail with 1062' AS t;
INSERT INTO mentorship_connections(created_at,mentor_id,mentee_id,status) VALUES (NOW(),1,2,'PENDING');
SELECT '2) re-open a rejected request = UPDATE of the same row' AS t;
UPDATE mentorship_connections SET status='REJECTED', responded_at=NOW() WHERE id=1;
UPDATE mentorship_connections SET status='PENDING', responded_at=NULL, intro_message='again' WHERE id=1;
SELECT id,status,intro_message,responded_at FROM mentorship_connections;
UPDATE mentorship_connections SET status='ACCEPTED' WHERE id=1;
INSERT INTO mentorship_connections(created_at,mentor_id,mentee_id,status) VALUES (NOW(),1,3,'ACCEPTED');
INSERT INTO bookings(created_at,connection_id,mentor_id,mentee_id,start_at,end_at,status,jitsi_room_id,reminder_24h_sent,reminder_15m_sent) VALUES (NOW(),1,1,2,'2026-12-14 10:00:00','2026-12-14 11:00:00','REQUESTED','r1',0,0);
SELECT '3) same start for same mentor (active) must fail via guard (1062)' AS t;
INSERT INTO bookings(created_at,connection_id,mentor_id,mentee_id,start_at,end_at,status,jitsi_room_id,reminder_24h_sent,reminder_15m_sent) VALUES (NOW(),(SELECT id FROM mentorship_connections WHERE mentor_id=1 AND mentee_id=3),1,3,'2026-12-14 10:00:00','2026-12-14 10:30:00','REQUESTED','r2',0,0);
SELECT '4) overlap query (mentor)' AS t;
SELECT '10:30-11:30 (expect 1)' AS cand, COUNT(*) AS overlaps FROM bookings b WHERE b.mentor_id=1 AND b.status IN ('REQUESTED','CONFIRMED') AND b.start_at < '2026-12-14 11:30:00' AND b.end_at > '2026-12-14 10:30:00'
UNION ALL SELECT '11:00-12:00 touching (expect 0)', COUNT(*) FROM bookings b WHERE b.mentor_id=1 AND b.status IN ('REQUESTED','CONFIRMED') AND b.start_at < '2026-12-14 12:00:00' AND b.end_at > '2026-12-14 11:00:00'
UNION ALL SELECT '09:00-10:00 touching (expect 0)', COUNT(*) FROM bookings b WHERE b.mentor_id=1 AND b.status IN ('REQUESTED','CONFIRMED') AND b.start_at < '2026-12-14 10:00:00' AND b.end_at > '2026-12-14 09:00:00'
UNION ALL SELECT '09:00-10:30 (expect 1)', COUNT(*) FROM bookings b WHERE b.mentor_id=1 AND b.status IN ('REQUESTED','CONFIRMED') AND b.start_at < '2026-12-14 10:30:00' AND b.end_at > '2026-12-14 09:00:00';
SELECT '5) cancelling frees the slot' AS t;
UPDATE bookings SET status='CANCELLED' WHERE id=1;
INSERT INTO bookings(created_at,connection_id,mentor_id,mentee_id,start_at,end_at,status,jitsi_room_id,reminder_24h_sent,reminder_15m_sent) VALUES (NOW(),(SELECT id FROM mentorship_connections WHERE mentor_id=1 AND mentee_id=3),1,3,'2026-12-14 10:00:00','2026-12-14 11:00:00','REQUESTED','r3',0,0);
SELECT id,status,start_at,active_slot FROM bookings;
SELECT '6) re-activating the cancelled booking while another is active must fail (1062 on UPDATE)' AS t;
UPDATE bookings SET status='CONFIRMED' WHERE id=1;
SELECT id,status FROM bookings;
