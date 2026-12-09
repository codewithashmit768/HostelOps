package com.hostelops.model.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Life cycle of a complaint:
 * OPEN -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED
 * (REJECTED can be set by the warden for invalid complaints.)
 */
public enum ComplaintStatus {
    OPEN, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED, REJECTED;

    /** Statuses that still need work. */
    public static final Set<ComplaintStatus> ACTIVE = EnumSet.of(OPEN, ASSIGNED, IN_PROGRESS);

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    /** Business rule: which transitions are allowed. */
    public boolean canMoveTo(ComplaintStatus target) {
        switch (this) {
            case OPEN:        return target == ASSIGNED || target == REJECTED;
            case ASSIGNED:    return target == IN_PROGRESS || target == ASSIGNED || target == REJECTED;
            case IN_PROGRESS: return target == RESOLVED || target == ASSIGNED;
            case RESOLVED:    return target == CLOSED || target == IN_PROGRESS;
            default:          return false;
        }
    }
}
