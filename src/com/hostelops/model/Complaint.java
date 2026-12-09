package com.hostelops.model;

import com.hostelops.model.enums.Category;
import com.hostelops.model.enums.ComplaintStatus;
import com.hostelops.model.enums.Priority;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.Map;

public class Complaint extends ServiceRequest implements Exportable {

    /**
     * Unit used for SLA calculation. HOURS in real use; can be switched to
     * MINUTES in config/app.properties so escalation can be shown in a demo.
     */
    private static ChronoUnit slaUnit = ChronoUnit.HOURS;

    /** Most urgent first; among equal priorities, the oldest first. */
    public static final Comparator<Complaint> BY_URGENCY =
            Comparator.comparingInt((Complaint c) -> c.getPriority().getWeight()).reversed()
                    .thenComparing(Complaint::getCreatedAt);

    public static final String CSV_HEADER =
            "ID,Title,Category,Priority,Status,Room,Student,Assigned To,Created,Resolved,Escalated,Rating";

    private String title;
    private String description;
    private Category category;
    private Priority priority = Priority.MEDIUM;
    private ComplaintStatus status = ComplaintStatus.OPEN;
    private String roomNo;
    private Integer assignedTo;
    private String assignedToName;
    private LocalDateTime resolvedAt;
    private boolean escalated;
    private String remarks;
    private Integer rating;
    private String feedback;

    public Complaint() {
        super();
    }

    public Complaint(int studentId, String title, String description,
                     Category category, Priority priority, String roomNo) {
        super(studentId);
        this.title = title;
        this.description = description;
        this.category = category;
        this.priority = priority;
        this.roomNo = roomNo;
    }

    public static void setSlaUnit(ChronoUnit unit) {
        slaUnit = unit;
    }

    public static ChronoUnit getSlaUnit() {
        return slaUnit;
    }

    @Override
    public String getTypeLabel() {
        return "Complaint";
    }

    @Override
    public LocalDateTime getDueAt() {
        return getCreatedAt() == null ? null : getCreatedAt().plus(priority.getSlaHours(), slaUnit);
    }

    @Override
    public boolean isOpen() {
        return status.isActive();
    }

    /** Raises the priority one level and marks the complaint as escalated. */
    public void escalate() {
        this.priority = priority.next();
        this.escalated = true;
        touch();
    }

    /** Hours taken to resolve, or -1 if not resolved yet. */
    public long getResolutionHours() {
        if (resolvedAt == null) {
            return -1;
        }
        return ChronoUnit.HOURS.between(getCreatedAt(), resolvedAt);
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = super.toMap();
        m.put("title", title);
        m.put("description", description);
        m.put("category", category.name());
        m.put("categoryLabel", category.getLabel());
        m.put("priority", priority.name());
        m.put("status", status.name());
        m.put("roomNo", roomNo);
        m.put("assignedTo", assignedTo);
        m.put("assignedToName", assignedToName);
        m.put("resolvedAt", resolvedAt);
        m.put("escalated", escalated);
        m.put("remarks", remarks);
        m.put("rating", rating);
        m.put("feedback", feedback);
        return m;
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                Exportable.csv(getId()), Exportable.csv(title), Exportable.csv(category.getLabel()),
                Exportable.csv(priority), Exportable.csv(status), Exportable.csv(roomNo),
                Exportable.csv(getStudentName()), Exportable.csv(assignedToName),
                Exportable.csv(fmt(getCreatedAt())), Exportable.csv(fmt(resolvedAt)),
                Exportable.csv(escalated ? "Yes" : "No"), Exportable.csv(rating));
    }

    private static String fmt(LocalDateTime t) {
        return t == null ? null : t.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    public String getTitle() { return title; }

    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }

    public void setDescription(String description) { this.description = description; }

    public Category getCategory() { return category; }

    public void setCategory(Category category) { this.category = category; }

    public Priority getPriority() { return priority; }

    public void setPriority(Priority priority) { this.priority = priority; }

    public ComplaintStatus getStatus() { return status; }

    public void setStatus(ComplaintStatus status) { this.status = status; }

    public String getRoomNo() { return roomNo; }

    public void setRoomNo(String roomNo) { this.roomNo = roomNo; }

    public Integer getAssignedTo() { return assignedTo; }

    public void setAssignedTo(Integer assignedTo) { this.assignedTo = assignedTo; }

    public String getAssignedToName() { return assignedToName; }

    public void setAssignedToName(String assignedToName) { this.assignedToName = assignedToName; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }

    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public boolean isEscalated() { return escalated; }

    public void setEscalated(boolean escalated) { this.escalated = escalated; }

    public String getRemarks() { return remarks; }

    public void setRemarks(String remarks) { this.remarks = remarks; }

    public Integer getRating() { return rating; }

    public void setRating(Integer rating) { this.rating = rating; }

    public String getFeedback() { return feedback; }

    public void setFeedback(String feedback) { this.feedback = feedback; }
}
