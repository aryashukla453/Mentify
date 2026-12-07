#!/bin/bash
# usage: race.sh "REPEATABLE READ" | "READ COMMITTED"
ISO="$1"
S="mysql -uroot -S /tmp/mysqlrun/m.sock mentify -N"
$S -e "DELETE FROM bookings; DELETE FROM mentorship_connections; INSERT INTO mentorship_connections(id,created_at,mentor_id,mentee_id,status) VALUES (1,NOW(),1,2,'ACCEPTED'),(2,NOW(),1,3,'ACCEPTED');"
CHECK="SELECT COUNT(*) FROM bookings b WHERE b.mentor_id=1 AND b.status IN ('REQUESTED','CONFIRMED') AND b.start_at < @e AND b.end_at > @s INTO @n;"
# Session A: books 10:00-11:00 and keeps the transaction open for 3 s
( $S -e "SET SESSION TRANSACTION ISOLATION LEVEL $ISO; START TRANSACTION; SELECT id FROM users WHERE id=2;
 SELECT id FROM users WHERE id=1 FOR UPDATE; SET @s='2026-12-14 10:00:00', @e='2026-12-14 11:00:00'; $CHECK
 SELECT IF(@n=0, 'A: no overlap, inserting', 'A: OVERLAP detected');
 INSERT INTO bookings(created_at,connection_id,mentor_id,mentee_id,start_at,end_at,status,jitsi_room_id,reminder_24h_sent,reminder_15m_sent) SELECT NOW(),1,1,2,@s,@e,'REQUESTED','rA',0,0 FROM DUAL WHERE @n=0;
 SELECT SLEEP(3); COMMIT;" > /tmp/A.out 2>&1 ) &
sleep 0.5
# Session B: its snapshot is taken at once, then it waits for the mentor-row lock, then books 10:30-11:30 (different start)
( $S -e "SET SESSION TRANSACTION ISOLATION LEVEL $ISO; START TRANSACTION; SELECT id FROM users WHERE id=3;
 SELECT id FROM users WHERE id=1 FOR UPDATE; SET @s='2026-12-14 10:30:00', @e='2026-12-14 11:30:00'; $CHECK
 SELECT IF(@n=0, 'B: no overlap seen, inserting', 'B: OVERLAP detected, refusing');
 INSERT INTO bookings(created_at,connection_id,mentor_id,mentee_id,start_at,end_at,status,jitsi_room_id,reminder_24h_sent,reminder_15m_sent) SELECT NOW(),2,1,3,@s,@e,'REQUESTED','rB',0,0 FROM DUAL WHERE @n=0;
 COMMIT;" > /tmp/B.out 2>&1 ) &
wait
echo "== isolation: $ISO"; cat /tmp/A.out | grep "^A:"; cat /tmp/B.out | grep "^B:"
echo -n "active bookings for the mentor: "; $S -e "SELECT COUNT(*) FROM bookings WHERE status IN ('REQUESTED','CONFIRMED')"
