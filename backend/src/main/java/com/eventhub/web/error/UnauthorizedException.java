package com.eventhub.web.error;

import org.springframework.http.HttpStatus;

/** 401 - credentials are missing or wrong. */
public class UnauthorizedException extends ApiException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
