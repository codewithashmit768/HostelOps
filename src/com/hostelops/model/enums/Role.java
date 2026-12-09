package com.hostelops.model.enums;

/** The three types of users of the system. */
public enum Role {
    STUDENT("Student"),
    WARDEN("Warden / Supervisor"),
    STAFF("Maintenance Staff");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
