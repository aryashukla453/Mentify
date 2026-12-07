package com.mentify.scheduling;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** A recurring weekly availability window (plain value, no JPA). */
public record WeeklyWindow(DayOfWeek day, LocalTime start, LocalTime end, int slotMinutes) {
}
