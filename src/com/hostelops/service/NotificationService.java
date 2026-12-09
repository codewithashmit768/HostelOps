package com.hostelops.service;

import com.hostelops.dao.NotificationDao;
import com.hostelops.dao.UserDao;
import com.hostelops.model.Notification;
import com.hostelops.model.User;
import com.hostelops.model.enums.Role;

import java.util.List;

public class NotificationService {

    private final NotificationDao notifications;
    private final UserDao users;

    public NotificationService(NotificationDao notifications, UserDao users) {
        this.notifications = notifications;
        this.users = users;
    }

    public void notify(int userId, String message) {
        notifications.save(new Notification(userId, message));
    }

    /** Overload: notify everyone with a given role. */
    public void notify(Role role, String message) {
        for (User u : users.findByRole(role)) {
            notify(u.getId(), message);
        }
    }

    public List<Notification> list(int userId) {
        return notifications.findByUser(userId, 20);
    }

    public int unread(int userId) {
        return notifications.countUnread(userId);
    }

    public void markAllRead(int userId) {
        notifications.markAllRead(userId);
    }
}
