package com.hostelops.dao;

import com.hostelops.model.Notification;

import java.util.List;

public interface NotificationDao extends Repository<Notification> {

    List<Notification> findByUser(int userId, int limit);

    int countUnread(int userId);

    void markAllRead(int userId);
}
