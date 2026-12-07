package com.mentify.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Type-safe binding for the "mentify.*" properties in application.properties. */
@ConfigurationProperties(prefix = "mentify")
public record MentifyProperties(
        @DefaultValue("Asia/Kolkata") String timezone,
        @DefaultValue Jitsi jitsi) {

    public record Jitsi(
            @DefaultValue("meet.jit.si") String domain,
            @DefaultValue("10") int joinEarlyMinutes,
            @DefaultValue("15") int joinLateMinutes) {
    }
}
