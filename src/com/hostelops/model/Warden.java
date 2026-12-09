package com.hostelops.model;

import com.hostelops.model.enums.Role;

import java.util.List;

public class Warden extends User {

    public Warden() {
        super();
    }

    public Warden(String name, String email, String phone) {
        super(name, email, phone);
    }

    @Override
    public Role getRole() {
        return Role.WARDEN;
    }

    @Override
    public List<String> getPermissions() {
        return List.of("complaint.view.all", "complaint.assign", "complaint.priority",
                "complaint.status", "announcement.manage", "laundry.manage",
                "staff.view", "report.view");
    }

    @Override
    public String getSubtitle() {
        return "Hostel Warden";
    }
}
