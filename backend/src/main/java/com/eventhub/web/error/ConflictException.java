package com.eventhub.web.error;

import org.springframework.http.HttpStatus;

/** 409 - the request conflicts with the current state (duplicate code, already cancelled, ...). */
public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
