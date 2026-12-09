package com.hostelops.model.enums;

/**
 * Complaint priority. Each level carries its own SLA (allowed time before
 * the complaint is automatically escalated) and a numeric weight that the
 * PriorityQueue uses for ordering.
 */
public enum Priority {
    LOW(72, 1),
    MEDIUM(48, 2),
    HIGH(24, 3),
    URGENT(4, 4);

    private final int slaHours;
    private final int weight;

    Priority(int slaHours, int weight) {
        this.slaHours = slaHours;
        this.weight = weight;
    }

    public int getSlaHours() {
        return slaHours;
    }

    public int getWeight() {
        return weight;
    }

    /** Next higher level, used when a complaint is escalated. */
    public Priority next() {
        return this == URGENT ? URGENT : values()[ordinal() + 1];
    }
}
