package com.hostelops.exception;

/** Laundry slot is full, in the past, or the student hit the booking limit. */
public class SlotUnavailableException extends HostelException {

    public SlotUnavailableException(String message) {
        super(message, 409);
    }
}
