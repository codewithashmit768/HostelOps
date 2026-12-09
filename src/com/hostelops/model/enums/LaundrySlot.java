package com.hostelops.model.enums;

import java.time.LocalTime;

/** Fixed three-hour laundry slots. */
public enum LaundrySlot {
    S06_09(6, 9), S09_12(9, 12), S12_15(12, 15), S15_18(15, 18), S18_21(18, 21);

    /** Number of washing machines, i.e. bookings allowed per slot. */
    public static final int CAPACITY = 3;

    private final LocalTime start;
    private final LocalTime end;

    LaundrySlot(int startHour, int endHour) {
        this.start = LocalTime.of(startHour, 0);
        this.end = LocalTime.of(endHour, 0);
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    public String getLabel() {
        return String.format("%02d:00 - %02d:00", start.getHour(), end.getHour());
    }
}
