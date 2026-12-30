package com.veer.library.exception;

/** Thrown when an id doesn't exist in the database. Becomes HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
