package com.hostelops.service;

import com.hostelops.dao.AnnouncementDao;
import com.hostelops.exception.AccessDeniedException;
import com.hostelops.exception.HostelException;
import com.hostelops.exception.NotFoundException;
import com.hostelops.model.Announcement;
import com.hostelops.model.User;
import com.hostelops.model.enums.AnnouncementType;
import com.hostelops.model.enums.Role;
import com.hostelops.util.ActivityLogger;
import com.hostelops.util.Validator;

import java.util.List;

public class AnnouncementService {

    private final AnnouncementDao announcements;
    private final NotificationService notifier;

    public AnnouncementService(AnnouncementDao announcements, NotificationService notifier) {
        this.announcements = announcements;
        this.notifier = notifier;
    }

    public List<Announcement> recent(int limit) {
        return announcements.findRecent(limit);
    }

    public Announcement post(User actor, String title, String message, String type, boolean pinned)
            throws HostelException {
        if (actor.getRole() != Role.WARDEN) {
            throw new AccessDeniedException("Only the warden can post announcements");
        }
        title = Validator.require("title", title, 3, 150);
        message = Validator.require("message", message, 5, 2000);
        AnnouncementType t = (type == null || type.isBlank())
                ? AnnouncementType.GENERAL : Validator.enumValue("type", type, AnnouncementType.class);

        Announcement a = new Announcement(title, message, t, actor.getId(), pinned);
        announcements.save(a);
        String prefix = switch (t) {
            case WATER_OUTAGE -> "Water alert: ";
            case POWER_OUTAGE -> "Power alert: ";
            default -> "Announcement: ";
        };
        notifier.notify(Role.STUDENT, prefix + title);
        notifier.notify(Role.STAFF, prefix + title);
        ActivityLogger.log(actor.getName(), "POSTED announcement '" + title + "'");
        return a;
    }

    public void delete(User actor, int id) throws HostelException {
        if (actor.getRole() != Role.WARDEN) {
            throw new AccessDeniedException("Only the warden can delete announcements");
        }
        if (!announcements.delete(id)) {
            throw new NotFoundException("Announcement", id);
        }
        ActivityLogger.log(actor.getName(), "DELETED announcement #" + id);
    }
}
