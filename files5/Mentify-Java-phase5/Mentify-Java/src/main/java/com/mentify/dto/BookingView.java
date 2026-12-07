package com.mentify.dto;

/** A session booking as shown to one participant. The can* flags are computed for the viewer and the current time. */
public class BookingView {

    private final Long id;
    private final String counterpartName;
    private final String dateLabel;
    private final String startTime;
    private final String endTime;
    private final int durationMinutes;
    private final String status;
    private final String topic;
    private final boolean canConfirm;
    private final boolean canReject;
    private final boolean canCancel;
    private final boolean canComplete;

    public BookingView(Long id, String counterpartName, String dateLabel, String startTime, String endTime,
                       int durationMinutes, String status, String topic, boolean canConfirm, boolean canReject,
                       boolean canCancel, boolean canComplete) {
        this.id = id;
        this.counterpartName = counterpartName;
        this.dateLabel = dateLabel;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMinutes = durationMinutes;
        this.status = status;
        this.topic = topic;
        this.canConfirm = canConfirm;
        this.canReject = canReject;
        this.canCancel = canCancel;
        this.canComplete = canComplete;
    }

    public Long getId() { return id; }
    public String getCounterpartName() { return counterpartName; }
    public String getDateLabel() { return dateLabel; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getStatus() { return status; }
    public String getTopic() { return topic; }
    public boolean isCanConfirm() { return canConfirm; }
    public boolean isCanReject() { return canReject; }
    public boolean isCanCancel() { return canCancel; }
    public boolean isCanComplete() { return canComplete; }
}
