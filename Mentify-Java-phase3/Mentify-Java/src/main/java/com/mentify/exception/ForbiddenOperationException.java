package com.mentify.exception;

import org.springframework.http.HttpStatus;

/** The user is authenticated but not allowed to perform this operation (HTTP 403). */
public class ForbiddenOperationException extends MentifyException {

    public ForbiddenOperationException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
