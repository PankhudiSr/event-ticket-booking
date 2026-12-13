package com.eventhub.web.error;

import org.springframework.http.HttpStatus;

/** Base class for expected, client-facing failures. Each subclass maps to one HTTP status. */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
