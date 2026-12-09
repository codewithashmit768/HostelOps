package com.hostelops.model;

import com.hostelops.model.enums.AnnouncementType;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class Announcement implements Identifiable, JsonSerializable {

    private int id;
    private String title;
    private String message;
    private AnnouncementType type = AnnouncementType.GENERAL;
    private int postedBy;
    private String postedByName;
    private boolean pinned;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Announcement() {
    }

    public Announcement(String title, String message, AnnouncementType type, int postedBy, boolean pinned) {
        this.title = title;
        this.message = message;
        this.type = type;
        this.postedBy = postedBy;
        this.pinned = pinned;
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("title", title);
        m.put("message", message);
        m.put("type", type.name());
        m.put("postedBy", postedBy);
        m.put("postedByName", postedByName);
        m.put("pinned", pinned);
        m.put("createdAt", createdAt);
        return m;
    }

    @Override
    public int getId() { return id; }

    @Override
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }

    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }

    public void setMessage(String message) { this.message = message; }

    public AnnouncementType getType() { return type; }

    public void setType(AnnouncementType type) { this.type = type; }

    public int getPostedBy() { return postedBy; }

    public void setPostedBy(int postedBy) { this.postedBy = postedBy; }

    public String getPostedByName() { return postedByName; }

    public void setPostedByName(String postedByName) { this.postedByName = postedByName; }

    public boolean isPinned() { return pinned; }

    public void setPinned(boolean pinned) { this.pinned = pinned; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
