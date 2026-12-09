package com.hostelops.dao.jdbc;

import com.hostelops.dao.AnnouncementDao;
import com.hostelops.dao.BookingDao;
import com.hostelops.dao.ComplaintDao;
import com.hostelops.dao.DaoFactory;
import com.hostelops.dao.NotificationDao;
import com.hostelops.dao.UserDao;

public class JdbcDaoFactory extends DaoFactory {

    private final UserDao users;
    private final ComplaintDao complaints;
    private final BookingDao bookings;
    private final AnnouncementDao announcements;
    private final NotificationDao notifications;

    public JdbcDaoFactory(DBConnection db) {
        this.users = new JdbcUserDao(db);
        this.complaints = new JdbcComplaintDao(db);
        this.bookings = new JdbcBookingDao(db);
        this.announcements = new JdbcAnnouncementDao(db);
        this.notifications = new JdbcNotificationDao(db);
    }

    @Override public UserDao users() { return users; }

    @Override public ComplaintDao complaints() { return complaints; }

    @Override public BookingDao bookings() { return bookings; }

    @Override public AnnouncementDao announcements() { return announcements; }

    @Override public NotificationDao notifications() { return notifications; }

    @Override public String describe() { return "MySQL (JDBC)"; }
}
