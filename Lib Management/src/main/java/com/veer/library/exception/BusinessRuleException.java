package com.veer.library.exception;

/**
 * Thrown when a request is valid but breaks a library rule,
 * e.g. "no copies left" or "member already has 3 books". Becomes HTTP 409 Conflict.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
