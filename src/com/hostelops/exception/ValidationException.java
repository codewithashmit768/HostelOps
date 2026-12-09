package com.hostelops.exception;

/** Thrown when user input is missing or invalid. */
public class ValidationException extends HostelException {

    private final String field;

    public ValidationException(String field, String message) {
        super(message, 400);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
