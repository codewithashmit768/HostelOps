package com.hostelops.dao;

import com.hostelops.config.AppConfig;
import com.hostelops.dao.jdbc.DBConnection;
import com.hostelops.dao.jdbc.JdbcDaoFactory;
import com.hostelops.dao.memory.MemoryDaoFactory;

/**
 * Abstract Factory: the rest of the program only talks to these DAO
 * interfaces and never knows whether data lives in MySQL or in memory.
 */
public abstract class DaoFactory {

    public abstract UserDao users();

    public abstract ComplaintDao complaints();

    public abstract BookingDao bookings();

    public abstract AnnouncementDao announcements();

    public abstract NotificationDao notifications();

    /** "MySQL (JDBC)" or "In-memory demo". */
    public abstract String describe();

    /**
     * Uses MySQL when it is reachable. If the driver or server is missing
     * and demo fallback is allowed, falls back to in-memory storage so the
     * project can still be demonstrated.
     */
    public static DaoFactory create(AppConfig config) {
        if (!config.isDemoMode()) {
            DBConnection db = DBConnection.init(config);
            try {
                db.testConnection();
                return new JdbcDaoFactory(db);
            } catch (Exception e) {
                System.err.println("[DB] Could not connect to MySQL: " + e.getMessage());
                if (!config.allowDemoFallback()) {
                    throw new IllegalStateException("MySQL is not reachable and demo fallback is off", e);
                }
                System.err.println("[DB] Falling back to IN-MEMORY demo mode (data is not saved).");
            }
        }
        return new MemoryDaoFactory();
    }
}
