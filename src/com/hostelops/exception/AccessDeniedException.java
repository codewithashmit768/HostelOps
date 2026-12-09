package com.hostelops.exception;

/** The logged-in user's role is not allowed to perform the action. */
public class AccessDeniedException extends HostelException {

    public AccessDeniedException(String message) {
        super(message, 403);
    }
}
