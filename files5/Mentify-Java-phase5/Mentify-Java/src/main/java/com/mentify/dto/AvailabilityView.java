package com.mentify.dto;

public class AvailabilityView {

    private final Long id;
    private final String dayOfWeek;
    private final String dayLabel;
    private final String startTime;
    private final String endTime;
    private final int slotMinutes;
    private final boolean active;

    public AvailabilityView(Long id, String dayOfWeek, String dayLabel, String startTime, String endTime,
                            int slotMinutes, boolean active) {
        this.id = id;
        this.dayOfWeek = dayOfWeek;
        this.dayLabel = dayLabel;
        this.startTime = startTime;
        this.endTime = endTime;
        this.slotMinutes = slotMinutes;
        this.active = active;
    }

    public Long getId() { return id; }
    public String getDayOfWeek() { return dayOfWeek; }
    public String getDayLabel() { return dayLabel; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public int getSlotMinutes() { return slotMinutes; }
    public boolean isActive() { return active; }
}
