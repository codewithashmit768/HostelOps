package com.hostelops.service;

import com.hostelops.dao.BookingDao;
import com.hostelops.dao.ComplaintDao;
import com.hostelops.dao.UserDao;
import com.hostelops.model.Complaint;
import com.hostelops.model.MaintenanceStaff;
import com.hostelops.model.User;
import com.hostelops.model.enums.BookingStatus;
import com.hostelops.model.enums.Category;
import com.hostelops.model.enums.ComplaintStatus;
import com.hostelops.model.enums.Role;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** Dashboard numbers and reports, computed per role. */
public class ReportService {

    private final ComplaintDao complaints;
    private final BookingDao bookings;
    private final UserDao users;

    public ReportService(ComplaintDao complaints, BookingDao bookings, UserDao users) {
        this.complaints = complaints;
        this.bookings = bookings;
        this.users = users;
    }

    public Map<String, Object> dashboard(User actor) {
        return switch (actor.getRole()) {
            case WARDEN -> wardenStats();
            case STAFF -> staffStats(actor);
            case STUDENT -> studentStats(actor);
        };
    }

    private Map<String, Object> wardenStats() {
        List<Complaint> all = complaints.findAll();
        Map<String, Object> m = new LinkedHashMap<>();
        Map<ComplaintStatus, Integer> byStatus = countStatuses(all);
        m.put("total", all.size());
        m.put("byStatus", byStatus);
        m.put("escalated", all.stream().filter(c -> c.isOpen() && c.isEscalated()).count());
        m.put("overdue", all.stream().filter(Complaint::isOverdue).count());
        m.put("newToday", all.stream().filter(c -> c.getCreatedAt().toLocalDate().equals(LocalDate.now())).count());
        m.put("pending", all.stream().filter(Complaint::isOpen).count());
        m.put("resolvedTotal", byStatus.get(ComplaintStatus.RESOLVED) + byStatus.get(ComplaintStatus.CLOSED));
        m.put("avgResolutionHours", round(all.stream().filter(c -> c.getResolvedAt() != null)
                .mapToLong(Complaint::getResolutionHours).average()));
        m.put("avgRating", round(all.stream().filter(c -> c.getRating() != null)
                .mapToInt(Complaint::getRating).average()));
        int finished = byStatus.get(ComplaintStatus.RESOLVED) + byStatus.get(ComplaintStatus.CLOSED);
        m.put("resolutionRate", all.isEmpty() ? 0 : Math.round(finished * 100.0 / all.size()));

        // active complaints per category (for the category bubbles)
        Map<String, Integer> activeByCategory = new LinkedHashMap<>();
        for (Category c : Category.values()) {
            activeByCategory.put(c.name(), 0);
        }
        all.stream().filter(Complaint::isOpen)
                .forEach(c -> activeByCategory.merge(c.getCategory().name(), 1, Integer::sum));
        m.put("activeByCategory", activeByCategory);
        m.put("byCategory", complaints.countByCategory());   // SQL GROUP BY
        m.put("staffWorkload", staffWorkload(all));
        m.put("trend", trend(all, 7));
        m.put("students", users.findByRole(Role.STUDENT).size());
        m.put("laundryToday", bookings.findBetween(LocalDate.now(), LocalDate.now()).stream()
                .filter(b -> b.getStatus() != BookingStatus.CANCELLED).count());
        return m;
    }

    private Map<String, Object> staffStats(User staff) {
        List<Complaint> mine = complaints.findByAssignee(staff.getId());
        Map<ComplaintStatus, Integer> byStatus = countStatuses(mine);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", mine.size());
        m.put("byStatus", byStatus);
        m.put("toStart", byStatus.get(ComplaintStatus.ASSIGNED));
        m.put("inProgress", byStatus.get(ComplaintStatus.IN_PROGRESS));
        m.put("completed", byStatus.get(ComplaintStatus.RESOLVED) + byStatus.get(ComplaintStatus.CLOSED));
        m.put("overdue", mine.stream().filter(Complaint::isOverdue).count());
        m.put("avgRating", round(mine.stream().filter(c -> c.getRating() != null)
                .mapToInt(Complaint::getRating).average()));
        return m;
    }

    private Map<String, Object> studentStats(User student) {
        List<Complaint> mine = complaints.findByStudent(student.getId());
        Map<ComplaintStatus, Integer> byStatus = countStatuses(mine);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", mine.size());
        m.put("byStatus", byStatus);
        m.put("pending", mine.stream().filter(Complaint::isOpen).count());
        m.put("inProgress", byStatus.get(ComplaintStatus.IN_PROGRESS));
        m.put("resolved", byStatus.get(ComplaintStatus.RESOLVED) + byStatus.get(ComplaintStatus.CLOSED));
        m.put("toRate", byStatus.get(ComplaintStatus.RESOLVED));
        m.put("upcomingLaundry", bookings.findByStudent(student.getId()).stream()
                .filter(b -> b.getStatus() == BookingStatus.BOOKED && !b.getBookingDate().isBefore(LocalDate.now()))
                .count());
        return m;
    }

    /** EnumMap with every status present (0 when none). */
    private Map<ComplaintStatus, Integer> countStatuses(List<Complaint> list) {
        Map<ComplaintStatus, Integer> map = new EnumMap<>(ComplaintStatus.class);
        for (ComplaintStatus s : ComplaintStatus.values()) {
            map.put(s, 0);
        }
        for (Complaint c : list) {
            map.merge(c.getStatus(), 1, Integer::sum);
        }
        return map;
    }

    private List<Map<String, Object>> staffWorkload(List<Complaint> all) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (User u : users.findByRole(Role.STAFF)) {
            long active = all.stream().filter(c -> c.isOpen() && c.getAssignedTo() != null
                    && c.getAssignedTo() == u.getId()).count();
            long done = all.stream().filter(c -> !c.isOpen() && c.getStatus() != ComplaintStatus.REJECTED
                    && c.getAssignedTo() != null && c.getAssignedTo() == u.getId()).count();
            OptionalDouble rating = all.stream().filter(c -> c.getAssignedTo() != null
                    && c.getAssignedTo() == u.getId() && c.getRating() != null).mapToInt(Complaint::getRating).average();
            Map<String, Object> row = new LinkedHashMap<>(u.toMap());
            row.put("active", active);
            row.put("completed", done);
            row.put("avgRating", round(rating));
            row.put("specializationLabel", u instanceof MaintenanceStaff m && m.getSpecialization() != null
                    ? m.getSpecialization().getLabel() : "General");
            rows.add(row);
        }
        return rows;
    }

    /** Complaints raised and resolved on each of the last n days. */
    private List<Map<String, Object>> trend(List<Complaint> all, int days) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", d);
            row.put("raised", all.stream().filter(c -> c.getCreatedAt().toLocalDate().equals(d)).count());
            row.put("resolved", all.stream().filter(c -> c.getResolvedAt() != null
                    && c.getResolvedAt().toLocalDate().equals(d)).count());
            out.add(row);
        }
        return out;
    }

    private static double round(OptionalDouble value) {
        return value.isPresent() ? Math.round(value.getAsDouble() * 10) / 10.0 : 0;
    }
}
