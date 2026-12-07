package com.mentify.dto;

import java.util.List;

public class DaySlotsView {

    private final String dateLabel;
    private final List<SlotView> slots;

    public DaySlotsView(String dateLabel, List<SlotView> slots) {
        this.dateLabel = dateLabel;
        this.slots = slots;
    }

    public String getDateLabel() { return dateLabel; }
    public List<SlotView> getSlots() { return slots; }
}
