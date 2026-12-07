package com.mentify.dto;

/** A mentorship request as shown to one of its two parties. The flags tell the page which buttons to offer. */
public class ConnectionView {

    private final Long id;
    private final String counterpartName;
    private final Long mentorProfileId;
    private final String status;
    private final String introMessage;
    private final String requestedAt;
    private final String respondedAt;
    private final boolean canAccept;
    private final boolean canReject;
    private final boolean canWithdraw;
    private final boolean canBook;

    public ConnectionView(Long id, String counterpartName, Long mentorProfileId, String status, String introMessage,
                          String requestedAt, String respondedAt, boolean canAccept, boolean canReject,
                          boolean canWithdraw, boolean canBook) {
        this.id = id;
        this.counterpartName = counterpartName;
        this.mentorProfileId = mentorProfileId;
        this.status = status;
        this.introMessage = introMessage;
        this.requestedAt = requestedAt;
        this.respondedAt = respondedAt;
        this.canAccept = canAccept;
        this.canReject = canReject;
        this.canWithdraw = canWithdraw;
        this.canBook = canBook;
    }

    public Long getId() { return id; }
    public String getCounterpartName() { return counterpartName; }
    public Long getMentorProfileId() { return mentorProfileId; }
    public String getStatus() { return status; }
    public String getIntroMessage() { return introMessage; }
    public String getRequestedAt() { return requestedAt; }
    public String getRespondedAt() { return respondedAt; }
    public boolean isCanAccept() { return canAccept; }
    public boolean isCanReject() { return canReject; }
    public boolean isCanWithdraw() { return canWithdraw; }
    public boolean isCanBook() { return canBook; }
}
