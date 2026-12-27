package com.applyforonce.tracker.ai;

import org.springframework.http.HttpStatus;

public class JobMatcherException extends RuntimeException {

    private final HttpStatus status;

    public JobMatcherException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
