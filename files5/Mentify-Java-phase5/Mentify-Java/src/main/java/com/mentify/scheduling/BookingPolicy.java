package com.mentify.scheduling;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Booking rules, configurable under mentify.booking.* in application.properties.
 *
 * @param minLeadMinutes    a session must start at least this many minutes from now
 * @param maxAdvanceDays    a session cannot be booked further ahead than this
 * @param allowedDurations  permitted session lengths (also permitted slot lengths of an availability window)
 * @param slotHorizonDays   how many days ahead the slot list for mentees looks
 */
@ConfigurationProperties(prefix = "mentify.booking")
public record BookingPolicy(
        @DefaultValue("60") int minLeadMinutes,
        @DefaultValue("60") int maxAdvanceDays,
        @DefaultValue({"30", "45", "60", "90"}) List<Integer> allowedDurations,
        @DefaultValue("14") int slotHorizonDays) {
}
