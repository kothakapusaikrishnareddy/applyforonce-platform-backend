package com.applyforonce.tracker.exception;

import com.applyforonce.tracker.entity.ApplicationStatus;

public class InvalidStatusChangeException extends RuntimeException {

    public InvalidStatusChangeException(ApplicationStatus from, ApplicationStatus to) {
        super("An application cannot move from " + from + " to " + to);
    }
}
