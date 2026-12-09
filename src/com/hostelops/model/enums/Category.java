package com.hostelops.model.enums;

/** Complaint categories. The staff specialisation uses the same enum. */
public enum Category {
    PLUMBING("Plumbing"),
    ELECTRICAL("Electrical"),
    CLEANING("Cleaning"),
    WATER_SUPPLY("Water Supply"),
    INTERNET("Wi-Fi / Internet"),
    FURNITURE("Furniture"),
    MESS("Mess / Food"),
    OTHER("Other");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
