package com.hostelops.model;

import com.hostelops.model.enums.Role;

import java.util.List;
import java.util.Map;

public class Student extends User {

    private String roomNo;
    private String block;

    public Student() {
        super();
    }

    public Student(String name, String email, String phone, String roomNo, String block) {
        super(name, email, phone);   // constructor chaining
        this.roomNo = roomNo;
        this.block = block;
    }

    @Override
    public Role getRole() {
        return Role.STUDENT;
    }

    @Override
    public List<String> getPermissions() {
        return List.of("complaint.create", "complaint.view.own", "complaint.feedback",
                "laundry.book", "announcement.view");
    }

    @Override
    public String getSubtitle() {
        return "Room " + roomNo + ", Block " + block;
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = super.toMap();   // reuse parent, then extend
        m.put("roomNo", roomNo);
        m.put("block", block);
        return m;
    }

    public String getRoomNo() { return roomNo; }

    public void setRoomNo(String roomNo) { this.roomNo = roomNo; }

    public String getBlock() { return block; }

    public void setBlock(String block) { this.block = block; }
}
