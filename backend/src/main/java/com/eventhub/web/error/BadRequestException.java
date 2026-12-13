package com.eventhub.web.error;

import org.springframework.http.HttpStatus;

/** 400 - the request is syntactically fine but violates an input rule. */
public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
