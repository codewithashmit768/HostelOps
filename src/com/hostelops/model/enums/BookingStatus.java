package com.hostelops.model.enums;

public enum BookingStatus {
    BOOKED, PICKED_UP, DELIVERED, COMPLETED, CANCELLED;

    public boolean isActive() {
        return this == BOOKED || this == PICKED_UP;
    }
}
