package com.mentify.scheduling;

import java.time.LocalDateTime;

/** A half-open time interval [start, end). Two intervals that only touch (end == start) do not overlap. */
public record Interval(LocalDateTime start, LocalDateTime end) {

    public boolean overlaps(Interval other) {
        return start.isBefore(other.end) && end.isAfter(other.start);
    }
}
