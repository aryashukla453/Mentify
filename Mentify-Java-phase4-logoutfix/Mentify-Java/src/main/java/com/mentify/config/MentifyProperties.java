package com.mentify.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Type-safe binding for the "mentify.*" properties in application.properties. */
@ConfigurationProperties(prefix = "mentify")
public record MentifyProperties(
        @DefaultValue("Asia/Kolkata") String timezone,
        @DefaultValue Jitsi jitsi,
        @DefaultValue Jwt jwt,
        @DefaultValue Admin admin,
        @DefaultValue Matching matching) {

    /** Weights of the rule-based mentor matching (any positive numbers; they are normalised to 100). */
    public record Matching(
            @DefaultValue("35") int weightSkills,
            @DefaultValue("30") int weightInterests,
            @DefaultValue("20") int weightExpertise,
            @DefaultValue("15") int weightExperience) {
    }


    /** JWT settings. The secret has no default: it must come from JWT_SECRET (min 32 bytes). */
    public record Jwt(
            String secret,
            @DefaultValue("60") long expiryMinutes,
            @DefaultValue("mentify_token") String cookieName,
            @DefaultValue("false") boolean cookieSecure) {
    }

    /** Optional bootstrap admin. Both values must be non-blank for the account to be created. */
    public record Admin(String email, String password) {
    }

    public record Jitsi(
            @DefaultValue("meet.jit.si") String domain,
            @DefaultValue("10") int joinEarlyMinutes,
            @DefaultValue("15") int joinLateMinutes) {
    }
}
