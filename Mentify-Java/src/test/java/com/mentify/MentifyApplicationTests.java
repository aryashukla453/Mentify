package com.mentify;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class MentifyApplicationTests {

    @Autowired
    private Clock clock;

    @Test
    void contextLoadsAndClockUsesConfiguredZone() {
        assertThat(clock.getZone().getId()).isEqualTo("Asia/Kolkata");
    }
}
