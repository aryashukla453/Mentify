package com.mentify.exception;

import org.springframework.http.HttpStatus;

/** The request is invalid or violates a business rule (HTTP 400). */
public class BadRequestException extends MentifyException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
