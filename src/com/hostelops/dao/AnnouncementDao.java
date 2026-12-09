package com.hostelops.dao;

import com.hostelops.model.Announcement;

import java.util.List;

public interface AnnouncementDao extends Repository<Announcement> {

    /** Pinned first, then newest first. */
    List<Announcement> findRecent(int limit);
}
