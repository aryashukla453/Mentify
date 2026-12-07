package com.mentify.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Chat thread of exactly one ACCEPTED connection. Because a conversation is tied to a connection,
 * "may this user read or post here?" is a single check: is the user the connection's mentor or mentee.
 */
@Entity
@Table(name = "conversations")
public class Conversation extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "connection_id", nullable = false, unique = true)
    private MentorshipConnection connection;

    protected Conversation() {
    }

    public Conversation(MentorshipConnection connection) {
        this.connection = connection;
    }

    public MentorshipConnection getConnection() { return connection; }
}
