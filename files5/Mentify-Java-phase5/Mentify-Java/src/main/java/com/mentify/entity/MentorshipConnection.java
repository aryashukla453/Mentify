package com.mentify.entity;

import com.mentify.entity.enums.ConnectionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Request-accept relationship between a mentee and a mentor (synopsis: "One-to-One Connections").
 * Chat and booking are only allowed once the connection is ACCEPTED.
 * One row per pair: a rejected request can be re-opened by updating the same row.
 */
@Entity
@Table(name = "mentorship_connections",
        uniqueConstraints = @UniqueConstraint(name = "uk_connection_pair", columnNames = {"mentor_id", "mentee_id"}))
public class MentorshipConnection extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentor_id", nullable = false)
    private User mentor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentee_id", nullable = false)
    private User mentee;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 15)
    private ConnectionStatus status = ConnectionStatus.PENDING;

    @Column(name = "intro_message", length = 500)
    private String introMessage;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    protected MentorshipConnection() {
    }

    public MentorshipConnection(User mentor, User mentee, String introMessage) {
        this.mentor = mentor;
        this.mentee = mentee;
        this.introMessage = introMessage;
    }

    public User getMentor() { return mentor; }
    public User getMentee() { return mentee; }
    public ConnectionStatus getStatus() { return status; }
    public void setStatus(ConnectionStatus status) { this.status = status; }
    public String getIntroMessage() { return introMessage; }
    public void setIntroMessage(String introMessage) { this.introMessage = introMessage; }
    public LocalDateTime getRespondedAt() { return respondedAt; }
    public void setRespondedAt(LocalDateTime respondedAt) { this.respondedAt = respondedAt; }
}
