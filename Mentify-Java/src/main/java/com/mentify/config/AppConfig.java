package com.mentify.config;

import jakarta.annotation.PostConstruct;
import java.time.Clock;
import java.time.ZoneId;
import java.util.TimeZone;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Application-wide beans. One Clock is injected wherever "now" is needed
 * (booking validation, reminders) so time logic is testable and uses a single time zone.
 */
@Configuration
public class AppConfig {

    private final MentifyProperties properties;

    public AppConfig(MentifyProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    void applyDefaultTimeZone() {
        TimeZone.setDefault(TimeZone.getTimeZone(properties.timezone()));
    }

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of(properties.timezone()));
    }
}
