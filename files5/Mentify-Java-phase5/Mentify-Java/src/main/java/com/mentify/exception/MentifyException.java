package com.mentify.exception;

import org.springframework.http.HttpStatus;

/** Base class of all business exceptions. Carries the HTTP status the handlers should return. */
public abstract class MentifyException extends RuntimeException {

    private final HttpStatus status;

    protected MentifyException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
