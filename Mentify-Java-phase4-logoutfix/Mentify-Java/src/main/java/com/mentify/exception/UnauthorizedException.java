package com.mentify.exception;

import org.springframework.http.HttpStatus;

/** Authentication failed: wrong credentials or missing/invalid token (HTTP 401). */
public class UnauthorizedException extends MentifyException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
