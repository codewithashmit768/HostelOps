package com.hostelops;

import com.hostelops.config.AppConfig;
import com.hostelops.dao.DaoFactory;
import com.hostelops.service.AnnouncementService;
import com.hostelops.service.AuthService;
import com.hostelops.service.BookingService;
import com.hostelops.service.ComplaintService;
import com.hostelops.service.EscalationService;
import com.hostelops.service.ExportService;
import com.hostelops.service.NotificationService;
import com.hostelops.service.ReportService;

/**
 * Wires every service together once. Both the web server and the Swing
 * console receive this same object, so they share one database and one
 * set of business rules.
 */
public class HostelApp {

    private final AppConfig config;
    private final DaoFactory dao;
    private final NotificationService notifications;
    private final AuthService auth;
    private final ComplaintService complaints;
    private final BookingService bookings;
    private final AnnouncementService announcements;
    private final ReportService reports;
    private final ExportService export;
    private final EscalationService escalation;

    public HostelApp(AppConfig config, DaoFactory dao) {
        this.config = config;
        this.dao = dao;
        this.notifications = new NotificationService(dao.notifications(), dao.users());
        this.auth = new AuthService(dao.users());
        this.complaints = new ComplaintService(dao.complaints(), dao.users(), notifications);
        this.bookings = new BookingService(dao.bookings(), notifications);
        this.announcements = new AnnouncementService(dao.announcements(), notifications);
        this.reports = new ReportService(dao.complaints(), dao.bookings(), dao.users());
        this.export = new ExportService(config.exportDir());
        // escalation locks on the ComplaintService object, the same monitor
        // its synchronized methods use
        this.escalation = new EscalationService(dao.complaints(), notifications, complaints);
    }

    public AppConfig config() { return config; }

    public DaoFactory dao() { return dao; }

    public NotificationService notifications() { return notifications; }

    public AuthService auth() { return auth; }

    public ComplaintService complaints() { return complaints; }

    public BookingService bookings() { return bookings; }

    public AnnouncementService announcements() { return announcements; }

    public ReportService reports() { return reports; }

    public ExportService export() { return export; }

    public EscalationService escalation() { return escalation; }
}
