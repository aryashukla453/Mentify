package com.mentify.entity;

import com.mentify.entity.enums.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** In-app notification (connection events, booking events, session reminders, new messages). */
@Entity
@Table(name = "notifications",
        indexes = @Index(name = "idx_notification_user_read", columnList = "user_id,is_read"))
public class Notification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private NotificationType type;

    @Column(nullable = false, length = 300)
    private String message;

    /** Page the notification should open, e.g. /sessions/12. */
    @Column(length = 200)
    private String link;

    /** Column is "is_read" because READ is a reserved word in MySQL. */
    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    protected Notification() {
    }

    public Notification(User user, NotificationType type, String message, String link) {
        this.user = user;
        this.type = type;
        this.message = message;
        this.link = link;
    }

    public User getUser() { return user; }
    public NotificationType getType() { return type; }
    public String getMessage() { return message; }
    public String getLink() { return link; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
}
