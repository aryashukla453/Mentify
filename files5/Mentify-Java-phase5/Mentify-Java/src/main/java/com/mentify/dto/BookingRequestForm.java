package com.mentify.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

/** A session request. The mentor comes from the URL and the mentee from the login, never from this form. */
public class BookingRequestForm {

    @NotNull(message = "Choose a time slot")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startAt;

    @NotNull(message = "Choose a duration")
    @Min(value = 15, message = "Duration is too short")
    @Max(value = 240, message = "Duration is too long")
    private Integer durationMinutes = 60;

    @Size(max = 200, message = "The topic must be at most 200 characters")
    private String topic;

    public LocalDateTime getStartAt() { return startAt; }
    public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
}
