package com.mentify.exception;

import org.springframework.http.HttpStatus;

/** The requested record does not exist (HTTP 404). */
public class ResourceNotFoundException extends MentifyException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }

    public ResourceNotFoundException(String resource, Object id) {
        super(HttpStatus.NOT_FOUND, resource + " not found with id " + id);
    }
}
