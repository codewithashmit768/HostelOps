package com.hostelops.dao.memory;

import com.hostelops.dao.AnnouncementDao;
import com.hostelops.dao.BookingDao;
import com.hostelops.dao.ComplaintDao;
import com.hostelops.dao.DaoFactory;
import com.hostelops.dao.NotificationDao;
import com.hostelops.dao.UserDao;
import com.hostelops.model.Announcement;
import com.hostelops.model.Complaint;
import com.hostelops.model.ComplaintUpdate;
import com.hostelops.model.LaundryBooking;
import com.hostelops.model.Notification;
import com.hostelops.model.Student;
import com.hostelops.model.User;
import com.hostelops.model.enums.LaundrySlot;
import com.hostelops.model.enums.Role;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * In-memory implementations of every DAO, written as small nested classes
 * that extend the generic InMemoryRepository. Used when MySQL is not
 * available (demo mode). Queries are written with the Stream API.
 */
public class MemoryDaoFactory extends DaoFactory {

    private final MemUserDao users = new MemUserDao();
    private final MemComplaintDao complaints = new MemComplaintDao();
    private final MemBookingDao bookings = new MemBookingDao();
    private final MemAnnouncementDao announcements = new MemAnnouncementDao();
    private final MemNotificationDao notifications = new MemNotificationDao();

    @Override public UserDao users() { return users; }

    @Override public ComplaintDao complaints() { return complaints; }

    @Override public BookingDao bookings() { return bookings; }

    @Override public AnnouncementDao announcements() { return announcements; }

    @Override public NotificationDao notifications() { return notifications; }

    @Override public String describe() { return "In-memory demo (not saved)"; }

    private String nameOf(Integer userId) {
        return userId == null ? null : users.findById(userId).map(User::getName).orElse(null);
    }

    // ------------------------------------------------------------------

    private static class MemUserDao extends InMemoryRepository<User> implements UserDao {
        @Override
        public Optional<User> findByEmail(String email) {
            return store.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        }

        @Override
        public List<User> findByRole(Role role) {
            return store.values().stream().filter(u -> u.getRole() == role)
                    .sorted(Comparator.comparing(User::getName)).collect(Collectors.toList());
        }
    }

    // ------------------------------------------------------------------

    private class MemComplaintDao extends InMemoryRepository<Complaint> implements ComplaintDao {

        private final List<ComplaintUpdate> updates = new CopyOnWriteArrayList<>();

        /** Mimics the SQL JOIN by filling in display names. */
        private Complaint enrich(Complaint c) {
            c.setStudentName(nameOf(c.getStudentId()));
            c.setAssignedToName(nameOf(c.getAssignedTo()));
            return c;
        }

        private List<Complaint> select(java.util.function.Predicate<Complaint> filter, Comparator<Complaint> order) {
            return store.values().stream().filter(filter).map(this::enrich).sorted(order)
                    .collect(Collectors.toList());
        }

        private final Comparator<Complaint> newestFirst =
                Comparator.comparing(Complaint::getCreatedAt).reversed();

        @Override
        public Optional<Complaint> findById(int id) {
            return super.findById(id).map(this::enrich);
        }

        @Override
        public List<Complaint> findAll() {
            return select(c -> true, newestFirst);
        }

        @Override
        public List<Complaint> findByStudent(int studentId) {
            return select(c -> c.getStudentId() == studentId, newestFirst);
        }

        @Override
        public List<Complaint> findByAssignee(int staffId) {
            return select(c -> c.getAssignedTo() != null && c.getAssignedTo() == staffId,
                    Comparator.comparing(Complaint::getUpdatedAt).reversed());
        }

        @Override
        public List<Complaint> findActive() {
            return select(Complaint::isOpen, Comparator.comparing(Complaint::getCreatedAt));
        }

        @Override
        public void addUpdate(ComplaintUpdate u) {
            u.setId(updates.size() + 1);
            updates.add(u);
        }

        @Override
        public List<ComplaintUpdate> findUpdates(int complaintId) {
            return updates.stream().filter(u -> u.getComplaintId() == complaintId)
                    .peek(u -> u.setUpdatedByName(nameOf(u.getUpdatedBy())))
                    .sorted(Comparator.comparing(ComplaintUpdate::getCreatedAt))
                    .collect(Collectors.toList());
        }

        @Override
        public Map<String, Integer> countByCategory() {
            return group(c -> c.getCategory().name());
        }

        @Override
        public Map<String, Integer> countByStatus() {
            return group(c -> c.getStatus().name());
        }

        private Map<String, Integer> group(Function<Complaint, String> key) {
            Map<String, Integer> counts = store.values().stream()
                    .collect(Collectors.groupingBy(key, Collectors.summingInt(c -> 1)));
            // sort by count, highest first (like ORDER BY COUNT(*) DESC)
            return counts.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
        }
    }

    // ------------------------------------------------------------------

    private class MemBookingDao extends InMemoryRepository<LaundryBooking> implements BookingDao {

        private LaundryBooking enrich(LaundryBooking b) {
            users.findById(b.getStudentId()).ifPresent(u -> {
                b.setStudentName(u.getName());
                if (u instanceof Student s) {
                    b.setRoomNo(s.getRoomNo());
                }
            });
            return b;
        }

        private final Comparator<LaundryBooking> byDateSlot =
                Comparator.comparing(LaundryBooking::getBookingDate).thenComparing(LaundryBooking::getSlot);

        @Override
        public Optional<LaundryBooking> findById(int id) {
            return super.findById(id).map(this::enrich);
        }

        @Override
        public List<LaundryBooking> findAll() {
            return store.values().stream().map(this::enrich).sorted(byDateSlot.reversed()).collect(Collectors.toList());
        }

        @Override
        public List<LaundryBooking> findByStudent(int studentId) {
            return store.values().stream().filter(b -> b.getStudentId() == studentId).map(this::enrich)
                    .sorted(byDateSlot.reversed()).collect(Collectors.toList());
        }

        @Override
        public List<LaundryBooking> findBetween(LocalDate from, LocalDate to) {
            return store.values().stream()
                    .filter(b -> !b.getBookingDate().isBefore(from) && !b.getBookingDate().isAfter(to))
                    .map(this::enrich).sorted(byDateSlot).collect(Collectors.toList());
        }

        @Override
        public int countActiveInSlot(LocalDate date, LaundrySlot slot) {
            return (int) store.values().stream()
                    .filter(b -> b.getBookingDate().equals(date) && b.getSlot() == slot && b.getStatus().isActive())
                    .count();
        }
    }

    // ------------------------------------------------------------------

    private class MemAnnouncementDao extends InMemoryRepository<Announcement> implements AnnouncementDao {

        private final Comparator<Announcement> order =
                Comparator.comparing(Announcement::isPinned).reversed()
                        .thenComparing(Comparator.comparing(Announcement::getCreatedAt).reversed());

        @Override
        public List<Announcement> findAll() {
            return findRecent(Integer.MAX_VALUE);
        }

        @Override
        public List<Announcement> findRecent(int limit) {
            return store.values().stream().peek(a -> a.setPostedByName(nameOf(a.getPostedBy())))
                    .sorted(order).limit(limit).collect(Collectors.toList());
        }
    }

    // ------------------------------------------------------------------

    private static class MemNotificationDao extends InMemoryRepository<Notification> implements NotificationDao {
        @Override
        public List<Notification> findByUser(int userId, int limit) {
            return store.values().stream().filter(n -> n.getUserId() == userId)
                    .sorted(Comparator.comparing(Notification::getCreatedAt).thenComparing(Notification::getId).reversed())
                    .limit(limit).collect(Collectors.toList());
        }

        @Override
        public int countUnread(int userId) {
            return (int) store.values().stream().filter(n -> n.getUserId() == userId && !n.isRead()).count();
        }

        @Override
        public void markAllRead(int userId) {
            store.values().stream().filter(n -> n.getUserId() == userId).forEach(n -> n.setRead(true));
        }
    }
}
