package com.hostelops.model;

import com.hostelops.model.enums.ComplaintStatus;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** One entry in a complaint's history (timeline). */
public class ComplaintUpdate implements Identifiable, JsonSerializable {

    private int id;
    private int complaintId;
    private ComplaintStatus status;
    private String note;
    private Integer updatedBy;      // null = system (auto escalation)
    private String updatedByName;
    private LocalDateTime createdAt = LocalDateTime.now();

    public ComplaintUpdate() {
    }

    public ComplaintUpdate(int complaintId, ComplaintStatus status, String note, Integer updatedBy) {
        this.complaintId = complaintId;
        this.status = status;
        this.note = note;
        this.updatedBy = updatedBy;
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("status", status.name());
        m.put("note", note);
        m.put("updatedByName", updatedByName == null ? "System" : updatedByName);
        m.put("createdAt", createdAt);
        return m;
    }

    @Override
    public int getId() { return id; }

    @Override
    public void setId(int id) { this.id = id; }

    public int getComplaintId() { return complaintId; }

    public void setComplaintId(int complaintId) { this.complaintId = complaintId; }

    public ComplaintStatus getStatus() { return status; }

    public void setStatus(ComplaintStatus status) { this.status = status; }

    public String getNote() { return note; }

    public void setNote(String note) { this.note = note; }

    public Integer getUpdatedBy() { return updatedBy; }

    public void setUpdatedBy(Integer updatedBy) { this.updatedBy = updatedBy; }

    public String getUpdatedByName() { return updatedByName; }

    public void setUpdatedByName(String updatedByName) { this.updatedByName = updatedByName; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
