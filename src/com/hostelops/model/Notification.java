package com.hostelops.model;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class Notification implements Identifiable, JsonSerializable {

    private int id;
    private int userId;
    private String message;
    private boolean read;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Notification() {
    }

    public Notification(int userId, String message) {
        this.userId = userId;
        this.message = message;
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("message", message);
        m.put("read", read);
        m.put("createdAt", createdAt);
        return m;
    }

    @Override
    public int getId() { return id; }

    @Override
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }

    public void setUserId(int userId) { this.userId = userId; }

    public String getMessage() { return message; }

    public void setMessage(String message) { this.message = message; }

    public boolean isRead() { return read; }

    public void setRead(boolean read) { this.read = read; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
