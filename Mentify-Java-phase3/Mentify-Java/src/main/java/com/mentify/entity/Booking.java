package com.mentify.entity;

import com.mentify.entity.enums.BookingStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * The single table for a mentorship session: a request becomes CONFIRMED, then COMPLETED.
 * It also carries the Jitsi room identifier, so authorisation for the video room is decided
 * by this row (participants only, CONFIRMED only, inside the join window).
 *
 * Double-booking protection lives in two places: BookingService (transaction + lock) and a
 * MySQL generated column "active_slot" with UNIQUE(mentor_id, active_slot), added at startup by
 * BookingSlotGuard. active_slot is intentionally not mapped here.
 */
@Entity
@Table(name = "bookings",
        indexes = {
                @Index(name = "idx_booking_mentor_start", columnList = "mentor_id,start_at"),
                @Index(name = "idx_booking_mentee_start", columnList = "mentee_id,start_at"),
                @Index(name = "idx_booking_status_start", columnList = "status,start_at")
        },
        uniqueConstraints = @UniqueConstraint(name = "uk_booking_room", columnNames = "jitsi_room_id"))
public class Booking extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "connection_id", nullable = false)
    private MentorshipConnection connection;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentor_id", nullable = false)
    private User mentor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentee_id", nullable = false)
    private User mentee;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 15)
    private BookingStatus status = BookingStatus.REQUESTED;

    @Column(length = 200)
    private String topic;

    /** Unguessable room name used for the Jitsi meeting; generated once, never changes. */
    @Column(name = "jitsi_room_id", nullable = false, updatable = false, length = 64)
    private String jitsiRoomId;

    @Column(name = "reminder_24h_sent", nullable = false)
    private boolean reminder24hSent = false;

    @Column(name = "reminder_15m_sent", nullable = false)
    private boolean reminder15mSent = false;

    protected Booking() {
    }

    public Booking(MentorshipConnection connection, LocalDateTime startAt, LocalDateTime endAt, String topic) {
        this.connection = connection;
        this.mentor = connection.getMentor();
        this.mentee = connection.getMentee();
        this.startAt = startAt;
        this.endAt = endAt;
        this.topic = topic;
    }

    @Override
    @PrePersist
    protected void onCreate() {
        super.onCreate();
        if (jitsiRoomId == null) {
            jitsiRoomId = "mentify-" + UUID.randomUUID().toString().replace("-", "");
        }
    }

    public boolean isParticipant(Long userId) {
        return userId != null && (userId.equals(mentor.getId()) || userId.equals(mentee.getId()));
    }

    public MentorshipConnection getConnection() { return connection; }
    public User getMentor() { return mentor; }
    public User getMentee() { return mentee; }
    public LocalDateTime getStartAt() { return startAt; }
    public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }
    public LocalDateTime getEndAt() { return endAt; }
    public void setEndAt(LocalDateTime endAt) { this.endAt = endAt; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getJitsiRoomId() { return jitsiRoomId; }
    public boolean isReminder24hSent() { return reminder24hSent; }
    public void setReminder24hSent(boolean sent) { this.reminder24hSent = sent; }
    public boolean isReminder15mSent() { return reminder15mSent; }
    public void setReminder15mSent(boolean sent) { this.reminder15mSent = sent; }
}
