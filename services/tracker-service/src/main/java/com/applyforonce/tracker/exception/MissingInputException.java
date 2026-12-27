package com.applyforonce.tracker.exception;

/** The user has to save something first, such as a resume. */
public class MissingInputException extends RuntimeException {

    public MissingInputException(String message) {
        super(message);
    }
}
