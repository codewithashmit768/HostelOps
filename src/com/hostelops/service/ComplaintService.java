package com.hostelops.service;

import com.hostelops.dao.ComplaintDao;
import com.hostelops.dao.UserDao;
import com.hostelops.exception.AccessDeniedException;
import com.hostelops.exception.HostelException;
import com.hostelops.exception.InvalidStatusTransitionException;
import com.hostelops.exception.NotFoundException;
import com.hostelops.exception.ValidationException;
import com.hostelops.model.Complaint;
import com.hostelops.model.ComplaintUpdate;
import com.hostelops.model.MaintenanceStaff;
import com.hostelops.model.Student;
import com.hostelops.model.User;
import com.hostelops.model.enums.Category;
import com.hostelops.model.enums.ComplaintStatus;
import com.hostelops.model.enums.Priority;
import com.hostelops.model.enums.Role;
import com.hostelops.util.ActivityLogger;
import com.hostelops.util.Validator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.stream.Collectors;

/**
 * All complaint business rules live here. Methods that change a complaint
 * are synchronized so a web request and the escalation thread can never
 * update the same complaint at the same moment.
 */
public class ComplaintService {

    private final ComplaintDao complaints;
    private final UserDao users;
    private final NotificationService notifier;

    public ComplaintService(ComplaintDao complaints, UserDao users, NotificationService notifier) {
        this.complaints = complaints;
        this.users = users;
        this.notifier = notifier;
    }

    // ------------------------------------------------------------ create

    public synchronized Complaint raise(User actor, String title, String description,
                                       String category, String priority) throws HostelException {
        if (!(actor instanceof Student student)) {
            throw new AccessDeniedException("Only students can raise complaints");
        }
        title = Validator.require("title", title, 5, 120);
        description = Validator.require("description", description, 10, 1000);
        Category cat = Validator.enumValue("category", category, Category.class);
        Priority pri = (priority == null || priority.isBlank())
                ? Priority.MEDIUM : Validator.enumValue("priority", priority, Priority.class);

        long openInCategory = complaints.findByStudent(student.getId()).stream()
                .filter(c -> c.isOpen() && c.getCategory() == cat).count();
        if (openInCategory >= 3) {
            throw new ValidationException("category",
                    "You already have 3 open " + cat.getLabel() + " complaints. Please wait for them to be resolved.");
        }

        Complaint c = new Complaint(student.getId(), title, description, cat, pri, student.getRoomNo());
        complaints.save(c);
        complaints.addUpdate(new ComplaintUpdate(c.getId(), ComplaintStatus.OPEN, "Complaint registered", student.getId()));
        notifier.notify(Role.WARDEN, "New " + pri + " complaint #" + c.getId() + " from room "
                + student.getRoomNo() + ": " + title);
        ActivityLogger.log(student.getName(), "RAISED complaint #" + c.getId() + " [" + cat + "]");
        return c;
    }

    // ------------------------------------------------------------ read

    /** Complaints the user is allowed to see (role based). */
    public List<Complaint> list(User actor) {
        return switch (actor.getRole()) {
            case STUDENT -> complaints.findByStudent(actor.getId());
            case STAFF -> complaints.findByAssignee(actor.getId());
            case WARDEN -> complaints.findAll();
        };
    }

    /** Overload: filtered by status. */
    public List<Complaint> list(User actor, ComplaintStatus status) {
        return list(actor, status, null);
    }

    /** Overload: filtered by status and category (either may be null). */
    public List<Complaint> list(User actor, ComplaintStatus status, Category category) {
        return list(actor).stream()
                .filter(c -> status == null || c.getStatus() == status)
                .filter(c -> category == null || c.getCategory() == category)
                .collect(Collectors.toList());
    }

    public Complaint get(User actor, int id) throws HostelException {
        Complaint c = complaints.findById(id).orElseThrow(() -> new NotFoundException("Complaint", id));
        boolean allowed = switch (actor.getRole()) {
            case WARDEN -> true;
            case STUDENT -> c.getStudentId() == actor.getId();
            case STAFF -> c.getAssignedTo() != null && c.getAssignedTo() == actor.getId();
        };
        if (!allowed) {
            throw new AccessDeniedException("You cannot view this complaint");
        }
        return c;
    }

    public List<ComplaintUpdate> history(User actor, int id) throws HostelException {
        get(actor, id);   // access check
        return complaints.findUpdates(id);
    }

    /**
     * Active complaints ordered by a PriorityQueue: URGENT first, then
     * oldest first within the same priority. This is the warden's work queue.
     */
    public List<Complaint> priorityQueue() {
        PriorityQueue<Complaint> pq = new PriorityQueue<>(Complaint.BY_URGENCY);
        pq.addAll(complaints.findActive());
        List<Complaint> ordered = new ArrayList<>();
        while (!pq.isEmpty()) {
            ordered.add(pq.poll());
        }
        return ordered;
    }

    // ------------------------------------------------------------ warden actions

    public synchronized Complaint assign(User actor, int id, int staffId) throws HostelException {
        requireRole(actor, Role.WARDEN, "Only the warden can assign complaints");
        Complaint c = get(actor, id);
        if (!c.isOpen()) {
            throw new ValidationException("status", "Only open complaints can be assigned");
        }
        User staff = users.findById(staffId).orElseThrow(() -> new NotFoundException("Staff member", staffId));
        if (staff.getRole() != Role.STAFF || !staff.isActive()) {
            throw new ValidationException("staff", staff.getName() + " is not an active maintenance staff member");
        }
        Integer previous = c.getAssignedTo();
        c.setAssignedTo(staffId);
        c.setStatus(ComplaintStatus.ASSIGNED);
        c.touch();
        complaints.update(c);
        complaints.addUpdate(new ComplaintUpdate(id, ComplaintStatus.ASSIGNED, "Assigned to " + staff.getName(), actor.getId()));

        notifier.notify(staffId, "New task #" + id + " (" + c.getPriority() + "): " + c.getTitle()
                + " - Room " + c.getRoomNo());
        notifier.notify(c.getStudentId(), "Your complaint #" + id + " was assigned to " + staff.getName());
        if (previous != null && previous != staffId) {
            notifier.notify(previous, "Task #" + id + " was reassigned to someone else");
        }
        ActivityLogger.log(actor.getName(), "ASSIGNED complaint #" + id + " to " + staff.getName());
        return c;
    }

    public synchronized Complaint changePriority(User actor, int id, String priority) throws HostelException {
        requireRole(actor, Role.WARDEN, "Only the warden can change priority");
        Priority p = Validator.enumValue("priority", priority, Priority.class);
        Complaint c = get(actor, id);
        Priority old = c.getPriority();
        c.setPriority(p);
        c.touch();
        complaints.update(c);
        complaints.addUpdate(new ComplaintUpdate(id, c.getStatus(), "Priority changed " + old + " -> " + p, actor.getId()));
        if (c.getAssignedTo() != null) {
            notifier.notify(c.getAssignedTo(), "Task #" + id + " priority is now " + p);
        }
        ActivityLogger.log(actor.getName(), "PRIORITY #" + id + " " + old + " -> " + p);
        return c;
    }

    // ------------------------------------------------------------ status changes

    public synchronized Complaint updateStatus(User actor, int id, String status, String note) throws HostelException {
        ComplaintStatus target = Validator.enumValue("status", status, ComplaintStatus.class);
        Complaint c = get(actor, id);

        if (actor.getRole() == Role.STUDENT) {
            throw new AccessDeniedException("Students cannot change complaint status");
        }
        if (actor.getRole() == Role.STAFF
                && target != ComplaintStatus.IN_PROGRESS && target != ComplaintStatus.RESOLVED) {
            throw new AccessDeniedException("Staff can only start or resolve their tasks");
        }
        if (!c.getStatus().canMoveTo(target)) {
            throw new InvalidStatusTransitionException(c.getStatus(), target);
        }
        if (target == ComplaintStatus.RESOLVED) {
            note = Validator.require("resolution remarks", note, 5, 500);
            c.setRemarks(note);
            c.setResolvedAt(LocalDateTime.now());
        }
        if (target == ComplaintStatus.REJECTED) {
            note = Validator.require("reason", note, 5, 500);
            c.setRemarks(note);
        }

        c.setStatus(target);
        c.touch();
        complaints.update(c);
        String text = (note == null || note.isBlank()) ? defaultNote(target) : note.trim();
        complaints.addUpdate(new ComplaintUpdate(id, target, text, actor.getId()));

        notifier.notify(c.getStudentId(), "Complaint #" + id + " is now " + target.name().replace('_', ' ')
                + (target == ComplaintStatus.RESOLVED ? ". Please rate the work." : ""));
        if (actor.getRole() == Role.STAFF) {
            notifier.notify(Role.WARDEN, actor.getName() + " marked #" + id + " as " + target);
        }
        ActivityLogger.log(actor.getName(), "STATUS #" + id + " -> " + target);
        return c;
    }

    // ------------------------------------------------------------ student actions

    public synchronized Complaint submitFeedback(User actor, int id, String rating, String comment) throws HostelException {
        requireRole(actor, Role.STUDENT, "Only the student who raised the complaint can rate it");
        Complaint c = get(actor, id);
        if (c.getStatus() != ComplaintStatus.RESOLVED) {
            throw new ValidationException("status", "You can rate a complaint only after it is resolved");
        }
        int stars = Validator.range("rating", rating, 1, 5);
        c.setRating(stars);
        c.setFeedback(comment == null ? null : comment.trim());
        c.setStatus(ComplaintStatus.CLOSED);
        c.touch();
        complaints.update(c);
        complaints.addUpdate(new ComplaintUpdate(id, ComplaintStatus.CLOSED,
                "Closed by student with " + stars + "/5 rating", actor.getId()));
        if (c.getAssignedTo() != null) {
            notifier.notify(c.getAssignedTo(), "Task #" + id + " was rated " + stars + "/5");
        }
        ActivityLogger.log(actor.getName(), "FEEDBACK #" + id + " " + stars + "/5");
        return c;
    }

    /** Student says the problem is not fixed: goes back to the staff member. */
    public synchronized Complaint reopen(User actor, int id, String reason) throws HostelException {
        requireRole(actor, Role.STUDENT, "Only the student can reopen a complaint");
        Complaint c = get(actor, id);
        if (c.getStatus() != ComplaintStatus.RESOLVED) {
            throw new ValidationException("status", "Only resolved complaints can be reopened");
        }
        reason = Validator.require("reason", reason, 5, 500);
        c.setStatus(ComplaintStatus.IN_PROGRESS);
        c.setResolvedAt(null);
        c.touch();
        complaints.update(c);
        complaints.addUpdate(new ComplaintUpdate(id, ComplaintStatus.IN_PROGRESS, "Reopened: " + reason, actor.getId()));
        if (c.getAssignedTo() != null) {
            notifier.notify(c.getAssignedTo(), "Task #" + id + " was reopened by the student: " + reason);
        }
        notifier.notify(Role.WARDEN, "Complaint #" + id + " was reopened by the student");
        ActivityLogger.log(actor.getName(), "REOPENED #" + id);
        return c;
    }

    // ------------------------------------------------------------ helpers

    /**
     * Suggests the best staff member for a complaint: same specialisation,
     * fewest active tasks (uses a HashMap to count workload).
     */
    public Optional<User> suggestStaff(Category category) {
        Map<Integer, Integer> workload = new HashMap<>();
        for (Complaint c : complaints.findActive()) {
            if (c.getAssignedTo() != null) {
                workload.merge(c.getAssignedTo(), 1, Integer::sum);
            }
        }
        return users.findByRole(Role.STAFF).stream()
                .filter(User::isActive)
                .filter(u -> u instanceof MaintenanceStaff m && m.getSpecialization() == category)
                .min(Comparator.comparingInt(u -> workload.getOrDefault(u.getId(), 0)));
    }

    /** Number of active tasks per staff id. */
    public Map<Integer, Integer> activeWorkload() {
        Map<Integer, Integer> workload = new HashMap<>();
        for (Complaint c : complaints.findActive()) {
            if (c.getAssignedTo() != null) {
                workload.merge(c.getAssignedTo(), 1, Integer::sum);
            }
        }
        return workload;
    }

    private static void requireRole(User actor, Role role, String message) throws AccessDeniedException {
        if (actor.getRole() != role) {
            throw new AccessDeniedException(message);
        }
    }

    private static String defaultNote(ComplaintStatus s) {
        return switch (s) {
            case IN_PROGRESS -> "Work started";
            case ASSIGNED -> "Assigned";
            case CLOSED -> "Closed";
            default -> "Status changed to " + s;
        };
    }
}
