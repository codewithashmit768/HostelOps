package com.hostelops.model.enums;

/** Laundry service types. */
public enum ServiceType {
    SELF_WASH("Self wash (machine slot)"),
    PICKUP_DELIVERY("Pickup & delivery");

    private final String label;

    ServiceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
