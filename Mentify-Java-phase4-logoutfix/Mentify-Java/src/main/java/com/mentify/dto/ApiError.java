package com.mentify.dto;

import java.time.Instant;
import java.util.Map;

/** JSON error body returned by every REST endpoint. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors) {
}
