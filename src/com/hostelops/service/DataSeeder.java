package com.hostelops.service;

import com.hostelops.dao.DaoFactory;
import com.hostelops.model.Announcement;
import com.hostelops.model.Complaint;
import com.hostelops.model.ComplaintUpdate;
import com.hostelops.model.LaundryBooking;
import com.hostelops.model.MaintenanceStaff;
import com.hostelops.model.Notification;
import com.hostelops.model.Student;
import com.hostelops.model.User;
import com.hostelops.model.Warden;
import com.hostelops.model.enums.AnnouncementType;
import com.hostelops.model.enums.BookingStatus;
import com.hostelops.model.enums.Category;
import com.hostelops.model.enums.ComplaintStatus;
import com.hostelops.model.enums.LaundrySlot;
import com.hostelops.model.enums.Priority;
import com.hostelops.model.enums.ServiceType;
import com.hostelops.util.PasswordUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Fills an empty database with realistic demo data so every screen has
 * something to show. Runs only when the users table is empty.
 * Every demo account uses the password: password123
 */
public class DataSeeder {

    public static final String DEMO_PASSWORD = "password123";

    private final DaoFactory dao;

    public DataSeeder(DaoFactory dao) {
        this.dao = dao;
    }

    public void seedIfEmpty() {
        if (dao.users().count() > 0) {
            return;
        }
        System.out.println("[Seed] Empty database, adding demo data...");
        String hash = PasswordUtil.hash(DEMO_PASSWORD);

        Warden warden = add(new Warden("Dr. Ramesh Kulkarni", "warden@hostel.edu", "9845012345"), hash);

        MaintenanceStaff raju = add(new MaintenanceStaff("Raju Plumbing", "raju@hostel.edu", "9876500001", Category.PLUMBING), hash);
        MaintenanceStaff suresh = add(new MaintenanceStaff("Suresh Electricals", "suresh@hostel.edu", "9876500002", Category.ELECTRICAL), hash);
        MaintenanceStaff lakshmi = add(new MaintenanceStaff("Lakshmi Housekeeping", "lakshmi@hostel.edu", "9876500003", Category.CLEANING), hash);
        MaintenanceStaff imran = add(new MaintenanceStaff("Imran Network", "imran@hostel.edu", "9876500004", Category.INTERNET), hash);
        MaintenanceStaff gopal = add(new MaintenanceStaff("Gopal Carpentry", "gopal@hostel.edu", "9876500005", Category.FURNITURE), hash);

        Student adhi = add(new Student("Adhikari Dash", "student@hostel.edu", "9900112233", "A-204", "A"), hash);
        Student priya = add(new Student("Priya Sharma", "priya@hostel.edu", "9900112234", "B-112", "B"), hash);
        Student rahul = add(new Student("Rahul Verma", "rahul@hostel.edu", "9900112235", "A-305", "A"), hash);
        Student sneha = add(new Student("Sneha Iyer", "sneha@hostel.edu", "9900112236", "C-018", "C"), hash);
        Student karthik = add(new Student("Karthik Rao", "karthik@hostel.edu", "9900112237", "B-221", "B"), hash);

        LocalDateTime now = LocalDateTime.now();

        // ---- complaints in different stages ----
        complaint(adhi, "Bathroom tap leaking continuously", "The tap in the common bathroom near room A-204 has been leaking since yesterday night, water is getting wasted.",
                Category.PLUMBING, Priority.HIGH, now.minusHours(30), ComplaintStatus.IN_PROGRESS, raju, warden, null, null);
        complaint(adhi, "Fan making loud noise", "Ceiling fan makes a grinding noise at high speed and wobbles. Feels unsafe.",
                Category.ELECTRICAL, Priority.MEDIUM, now.minusDays(4), ComplaintStatus.CLOSED, suresh, warden, 5, "Fixed quickly, thanks!");
        complaint(adhi, "Wi-Fi not reaching room", "Hostel Wi-Fi signal drops to zero inside room A-204 after 10 pm. Cannot submit assignments.",
                Category.INTERNET, Priority.MEDIUM, now.minusHours(5), ComplaintStatus.OPEN, null, warden, null, null);
        complaint(priya, "No water supply on 1st floor", "There is no water in the B-block first floor washrooms since morning.",
                Category.WATER_SUPPLY, Priority.URGENT, now.minusHours(2), ComplaintStatus.OPEN, null, warden, null, null);
        complaint(priya, "Room not cleaned for 3 days", "Housekeeping has not visited B-112 for three days. Dustbin is overflowing.",
                Category.CLEANING, Priority.LOW, now.minusDays(2), ComplaintStatus.ASSIGNED, lakshmi, warden, null, null);
        complaint(rahul, "Study table drawer broken", "The drawer of the study table came off its rail and does not close.",
                Category.FURNITURE, Priority.LOW, now.minusDays(6), ComplaintStatus.RESOLVED, gopal, warden, null, null);
        complaint(rahul, "Tube light flickering", "The tube light in A-305 keeps flickering, hard to study at night.",
                Category.ELECTRICAL, Priority.MEDIUM, now.minusHours(60), ComplaintStatus.ASSIGNED, suresh, warden, null, null);
        complaint(sneha, "Geyser not heating", "Geyser in C-block washroom gives only cold water since two days.",
                Category.ELECTRICAL, Priority.HIGH, now.minusDays(3), ComplaintStatus.CLOSED, suresh, warden, 4, "Works now, took a day though.");
        complaint(sneha, "Blocked wash basin", "Wash basin near C-018 is blocked and water is not draining.",
                Category.PLUMBING, Priority.MEDIUM, now.minusDays(1), ComplaintStatus.RESOLVED, raju, warden, null, null);
        complaint(karthik, "Mess food quality", "Rice served at dinner was undercooked for the last two days.",
                Category.MESS, Priority.LOW, now.minusHours(20), ComplaintStatus.OPEN, null, warden, null, null);
        complaint(karthik, "LAN port not working", "The LAN port in B-221 is dead. Tried two cables.",
                Category.INTERNET, Priority.MEDIUM, now.minusDays(5), ComplaintStatus.CLOSED, imran, warden, 3, "Fixed after a reminder.");
        complaint(priya, "Door lock jammed", "Room door lock gets stuck and needs force to open.",
                Category.FURNITURE, Priority.HIGH, now.minusHours(10), ComplaintStatus.IN_PROGRESS, gopal, warden, null, null);

        // ---- laundry bookings this week ----
        LocalDate today = LocalDate.now();
        booking(priya, today.plusDays(1), LaundrySlot.S06_09, ServiceType.SELF_WASH);
        booking(rahul, today.plusDays(1), LaundrySlot.S06_09, ServiceType.SELF_WASH);
        booking(sneha, today.plusDays(1), LaundrySlot.S06_09, ServiceType.PICKUP_DELIVERY);
        booking(karthik, today.plusDays(1), LaundrySlot.S09_12, ServiceType.SELF_WASH);
        booking(adhi, today.plusDays(2), LaundrySlot.S18_21, ServiceType.PICKUP_DELIVERY);
        booking(rahul, today.plusDays(3), LaundrySlot.S15_18, ServiceType.SELF_WASH);
        booking(sneha, today.plusDays(3), LaundrySlot.S15_18, ServiceType.SELF_WASH);
        booking(priya, today.plusDays(4), LaundrySlot.S12_15, ServiceType.PICKUP_DELIVERY);
        LaundryBooking done = booking(karthik, today.minusDays(1), LaundrySlot.S09_12, ServiceType.PICKUP_DELIVERY);
        done.setStatus(BookingStatus.DELIVERED);
        dao.bookings().update(done);

        // ---- announcements ----
        announcement(warden, "Water supply shutdown on Saturday",
                "Overhead tank cleaning on Saturday from 10:00 AM to 2:00 PM. Please store water in advance.",
                AnnouncementType.WATER_OUTAGE, true, now.minusHours(6));
        announcement(warden, "Scheduled power cut - Block B",
                "BESCOM maintenance work: no power in Block B on Thursday 2:00 PM to 4:00 PM. Inverter backup for corridor lights only.",
                AnnouncementType.POWER_OUTAGE, false, now.minusDays(1));
        announcement(warden, "Hostel day celebrations",
                "Hostel day on 5th December. Cultural event registrations are open at the warden office.",
                AnnouncementType.EVENT, false, now.minusDays(2));
        announcement(warden, "Pest control in all blocks",
                "Pest control will be done on Sunday morning. Keep food items sealed and rooms unlocked between 9 and 11 AM.",
                AnnouncementType.MAINTENANCE, false, now.minusDays(3));

        dao.notifications().save(new Notification(adhi.getId(), "Welcome to HostelOps! Raise complaints and book laundry from here."));
        System.out.println("[Seed] Done. Demo password for every account: " + DEMO_PASSWORD);
    }

    private <T extends User> T add(T user, String hash) {
        user.setPasswordHash(hash);
        user.setCreatedAt(LocalDateTime.now().minusDays(30));
        dao.users().save(user);
        return user;
    }

    private void complaint(Student s, String title, String desc, Category cat, Priority pri, LocalDateTime created,
                           ComplaintStatus finalStatus, MaintenanceStaff staff, Warden warden,
                           Integer rating, String feedback) {
        Complaint c = new Complaint(s.getId(), title, desc, cat, pri, s.getRoomNo());
        c.setCreatedAt(created);
        c.setUpdatedAt(created);
        dao.complaints().save(c);

        List<ComplaintUpdate> history = new ArrayList<>();
        history.add(new ComplaintUpdate(c.getId(), ComplaintStatus.OPEN, "Complaint registered", s.getId()));
        LocalDateTime t = created;
        if (staff != null) {
            t = t.plusHours(1);
            c.setAssignedTo(staff.getId());
            history.add(new ComplaintUpdate(c.getId(), ComplaintStatus.ASSIGNED, "Assigned to " + staff.getName(), warden.getId()));
        }
        if (finalStatus.ordinal() >= ComplaintStatus.IN_PROGRESS.ordinal() && staff != null) {
            t = t.plusHours(2);
            history.add(new ComplaintUpdate(c.getId(), ComplaintStatus.IN_PROGRESS, "Work started", staff.getId()));
        }
        if (finalStatus.ordinal() >= ComplaintStatus.RESOLVED.ordinal() && staff != null) {
            t = t.plusHours(5);
            c.setResolvedAt(t);
            c.setRemarks("Issue inspected and repaired. Checked working condition with the student.");
            history.add(new ComplaintUpdate(c.getId(), ComplaintStatus.RESOLVED, c.getRemarks(), staff.getId()));
        }
        if (finalStatus == ComplaintStatus.CLOSED) {
            t = t.plusHours(3);
            c.setRating(rating);
            c.setFeedback(feedback);
            history.add(new ComplaintUpdate(c.getId(), ComplaintStatus.CLOSED,
                    "Closed by student with " + rating + "/5 rating", s.getId()));
        }
        // spread the history timestamps out realistically
        LocalDateTime stamp = created;
        LocalDateTime latest = LocalDateTime.now().minusMinutes(5);
        for (ComplaintUpdate u : history) {
            u.setCreatedAt(stamp.isAfter(latest) ? latest : stamp);
            dao.complaints().addUpdate(u);
            stamp = stamp.plusHours(u.getStatus() == ComplaintStatus.ASSIGNED ? 2 : 3);
        }
        c.setStatus(finalStatus);
        c.setUpdatedAt(history.get(history.size() - 1).getCreatedAt());
        if (c.getResolvedAt() != null && c.getResolvedAt().isAfter(LocalDateTime.now())) {
            c.setResolvedAt(LocalDateTime.now().minusMinutes(30));
        }
        dao.complaints().update(c);
    }

    private LaundryBooking booking(Student s, LocalDate date, LaundrySlot slot, ServiceType type) {
        LaundryBooking b = new LaundryBooking(s.getId(), date, slot, type);
        return dao.bookings().save(b);
    }

    private void announcement(Warden w, String title, String msg, AnnouncementType type, boolean pinned, LocalDateTime at) {
        Announcement a = new Announcement(title, msg, type, w.getId(), pinned);
        a.setCreatedAt(at);
        dao.announcements().save(a);
    }
}
