package com.javaboard.exception;

import org.springframework.http.HttpStatus;

/**
 * A request that breaks a business rule. Returned to API clients as a ProblemDetail with the given status
 * and message, so the message must be safe to show to users.
 */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
