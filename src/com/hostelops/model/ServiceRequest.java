package com.hostelops.model;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Abstract parent of everything a student requests from the hostel
 * (a Complaint or a LaundryBooking). Holds the common fields and
 * declares abstract methods each subclass implements its own way.
 */
public abstract class ServiceRequest implements Identifiable, JsonSerializable {

    private int id;
    private int studentId;
    private String studentName;          // filled by a JOIN, display only
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected ServiceRequest() {
    }

    protected ServiceRequest(int studentId) {
        this.studentId = studentId;
    }

    /** Human readable type, e.g. "Complaint" or "Laundry". */
    public abstract String getTypeLabel();

    /** When this request should be finished. */
    public abstract LocalDateTime getDueAt();

    /** Whether the request still needs action. */
    public abstract boolean isOpen();

    /** Template method: uses the abstract methods above. */
    public boolean isOverdue() {
        return isOpen() && getDueAt() != null && LocalDateTime.now().isAfter(getDueAt());
    }

    public void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("type", getTypeLabel());
        m.put("studentId", studentId);
        m.put("studentName", studentName);
        m.put("createdAt", createdAt);
        m.put("updatedAt", updatedAt);
        m.put("dueAt", getDueAt());
        m.put("overdue", isOverdue());
        return m;
    }

    @Override
    public int getId() { return id; }

    @Override
    public void setId(int id) { this.id = id; }

    public int getStudentId() { return studentId; }

    public void setStudentId(int studentId) { this.studentId = studentId; }

    public String getStudentName() { return studentName; }

    public void setStudentName(String studentName) { this.studentName = studentName; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
