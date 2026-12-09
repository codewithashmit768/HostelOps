package com.hostelops.exception;

/**
 * Base class of all user-defined (checked) exceptions in the project.
 * Each subclass carries the HTTP status code the web layer should send.
 */
public class HostelException extends Exception {

    private final int statusCode;

    public HostelException(String message) {
        this(message, 400);
    }

    public HostelException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
