package com.hostelops.model;

import com.hostelops.model.enums.Category;
import com.hostelops.model.enums.Role;

import java.util.List;
import java.util.Map;

public class MaintenanceStaff extends User {

    private Category specialization;

    public MaintenanceStaff() {
        super();
    }

    public MaintenanceStaff(String name, String email, String phone, Category specialization) {
        super(name, email, phone);
        this.specialization = specialization;
    }

    @Override
    public Role getRole() {
        return Role.STAFF;
    }

    @Override
    public List<String> getPermissions() {
        return List.of("task.view.assigned", "complaint.status", "announcement.view");
    }

    @Override
    public String getSubtitle() {
        return (specialization == null ? "General" : specialization.getLabel()) + " staff";
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = super.toMap();
        m.put("specialization", specialization == null ? null : specialization.name());
        m.put("specializationLabel", specialization == null ? "General" : specialization.getLabel());
        return m;
    }

    public Category getSpecialization() { return specialization; }

    public void setSpecialization(Category specialization) { this.specialization = specialization; }
}
