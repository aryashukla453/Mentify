package com.mentify.dto;

/** One free slot a mentee can pick. "value" is the ISO local date-time that is posted back as startAt. */
public class SlotView {

    private final String value;
    private final String startTime;
    private final String endTime;
    private final int minutes;

    public SlotView(String value, String startTime, String endTime, int minutes) {
        this.value = value;
        this.startTime = startTime;
        this.endTime = endTime;
        this.minutes = minutes;
    }

    public String getValue() { return value; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public int getMinutes() { return minutes; }
}
