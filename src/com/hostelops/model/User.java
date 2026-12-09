package com.hostelops.model;

import com.hostelops.model.enums.Role;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Abstract base class for every user. Student, Warden and MaintenanceStaff
 * inherit the common fields and override the abstract methods
 * (runtime polymorphism).
 */
public abstract class User implements Identifiable, JsonSerializable {

    private int id;
    private String name;
    private String email;
    private String passwordHash;   // never sent to the browser
    private String phone;
    private boolean active = true;
    private LocalDateTime createdAt = LocalDateTime.now();

    protected User() {
    }

    protected User(String name, String email, String phone) {
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    /** Each subclass reports its own role. */
    public abstract Role getRole();

    /** Features this user may access; overridden per role. */
    public abstract List<String> getPermissions();

    /** Short text shown under the name in the UI. */
    public abstract String getSubtitle();

    public boolean hasPermission(String permission) {
        return getPermissions().contains(permission);
    }

    public String getInitials() {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", name);
        m.put("email", email);
        m.put("phone", phone);
        m.put("role", getRole().name());
        m.put("roleLabel", getRole().getLabel());
        m.put("subtitle", getSubtitle());
        m.put("initials", getInitials());
        m.put("active", active);
        return m;
    }

    @Override
    public String toString() {
        return name + " (" + getRole().getLabel() + ")";
    }

    // ----- getters and setters (encapsulation) -----

    @Override
    public int getId() { return id; }

    @Override
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }

    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getPhone() { return phone; }

    public void setPhone(String phone) { this.phone = phone; }

    public boolean isActive() { return active; }

    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
