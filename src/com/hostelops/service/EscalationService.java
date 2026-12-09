package com.hostelops.service;

import com.hostelops.dao.ComplaintDao;
import com.hostelops.model.Complaint;
import com.hostelops.model.ComplaintUpdate;
import com.hostelops.model.enums.Priority;
import com.hostelops.model.enums.Role;
import com.hostelops.util.ActivityLogger;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * MULTITHREADING: a background thread wakes up every few seconds and
 * escalates complaints that crossed their SLA (URGENT 4h, HIGH 24h,
 * MEDIUM 48h, LOW 72h). Escalation raises the priority one level and
 * alerts the warden and the assigned staff member.
 */
public class EscalationService implements Runnable {

    private final ComplaintDao complaints;
    private final NotificationService notifier;
    private final Object lock;          // same lock as ComplaintService
    private ScheduledExecutorService scheduler;

    public EscalationService(ComplaintDao complaints, NotificationService notifier, Object lock) {
        this.complaints = complaints;
        this.notifier = notifier;
        this.lock = lock;
    }

    public void start(int intervalSeconds) {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "escalation-thread");
            t.setDaemon(true);   // does not keep the JVM alive
            return t;
        });
        scheduler.scheduleAtFixedRate(this, 5, intervalSeconds, TimeUnit.SECONDS);
        System.out.println("[Escalation] Running every " + intervalSeconds + "s, SLA unit = "
                + Complaint.getSlaUnit());
    }

    public void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    @Override
    public void run() {
        try {
            int count = checkNow();
            if (count > 0) {
                System.out.println("[Escalation] Escalated " + count + " complaint(s) on " + Thread.currentThread().getName());
            }
        } catch (RuntimeException e) {
            // an exception must not kill the scheduled thread
            System.err.println("[Escalation] Check failed: " + e.getMessage());
        }
    }

    /** One pass. Public so it can also be triggered from the GUI. */
    public int checkNow() {
        int escalated = 0;
        synchronized (lock) {
            for (Complaint c : complaints.findActive()) {
                if (!c.isEscalated() && c.isOverdue()) {
                    Priority old = c.getPriority();
                    c.escalate();
                    complaints.update(c);
                    String note = "Auto-escalated: not resolved within " + old.getSlaHours() + " "
                            + Complaint.getSlaUnit().toString().toLowerCase() + " SLA. Priority " + old
                            + " -> " + c.getPriority();
                    complaints.addUpdate(new ComplaintUpdate(c.getId(), c.getStatus(), note, null));
                    notifier.notify(Role.WARDEN, "ESCALATED #" + c.getId() + " (" + c.getTitle() + ", room "
                            + c.getRoomNo() + ") is overdue");
                    if (c.getAssignedTo() != null) {
                        notifier.notify(c.getAssignedTo(), "Task #" + c.getId() + " is overdue and was escalated to "
                                + c.getPriority());
                    }
                    ActivityLogger.log("SYSTEM", "ESCALATED #" + c.getId() + " " + old + " -> " + c.getPriority());
                    escalated++;
                }
            }
        }
        return escalated;
    }
}
