package com.mentify.entity.enums;

/** Lifecycle of a booking. Only REQUESTED and CONFIRMED occupy a mentor's time slot. */
public enum BookingStatus {
    REQUESTED, CONFIRMED, REJECTED, CANCELLED, COMPLETED
}
