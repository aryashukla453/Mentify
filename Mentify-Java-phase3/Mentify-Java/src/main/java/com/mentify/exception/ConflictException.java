package com.mentify.exception;

import org.springframework.http.HttpStatus;

/** The request conflicts with current state, e.g. a time slot is already booked (HTTP 409). */
public class ConflictException extends MentifyException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
