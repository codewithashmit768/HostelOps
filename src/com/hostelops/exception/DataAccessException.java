package com.hostelops.exception;

/**
 * Unchecked wrapper around SQLException so DAO interfaces stay clean.
 * The original SQLException is kept as the cause (exception chaining).
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
