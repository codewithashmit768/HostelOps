package com.hostelops.exception;

/** Wrong email/password, or no valid session. */
public class AuthenticationException extends HostelException {

    public AuthenticationException(String message) {
        super(message, 401);
    }
}
