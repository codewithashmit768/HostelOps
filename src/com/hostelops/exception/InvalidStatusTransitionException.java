package com.hostelops.exception;

import com.hostelops.model.enums.ComplaintStatus;

/** e.g. trying to move a CLOSED complaint back to IN_PROGRESS. */
public class InvalidStatusTransitionException extends HostelException {

    public InvalidStatusTransitionException(ComplaintStatus from, ComplaintStatus to) {
        super("A complaint cannot move from " + from + " to " + to, 409);
    }
}
