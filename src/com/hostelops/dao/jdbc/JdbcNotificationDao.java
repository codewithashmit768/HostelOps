package com.hostelops.dao.jdbc;

import com.hostelops.dao.NotificationDao;
import com.hostelops.model.Notification;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcNotificationDao extends JdbcDao<Notification> implements NotificationDao {

    public JdbcNotificationDao(DBConnection db) {
        super(db);
    }

    @Override
    protected Notification map(ResultSet rs) throws SQLException {
        Notification n = new Notification(rs.getInt("user_id"), rs.getString("message"));
        n.setId(rs.getInt("id"));
        n.setRead(rs.getBoolean("is_read"));
        n.setCreatedAt(toDateTime(rs.getTimestamp("created_at")));
        return n;
    }

    @Override
    public Optional<Notification> findById(int id) {
        return queryOne("SELECT * FROM notifications WHERE id = ?", id);
    }

    @Override
    public List<Notification> findAll() {
        return queryList("SELECT * FROM notifications ORDER BY created_at DESC");
    }

    @Override
    public List<Notification> findByUser(int userId, int limit) {
        return queryList("SELECT * FROM notifications WHERE user_id = ? ORDER BY created_at DESC, id DESC LIMIT ?",
                userId, limit);
    }

    @Override
    public int countUnread(int userId) {
        return queryInt("SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE", userId);
    }

    @Override
    public void markAllRead(int userId) {
        execute("UPDATE notifications SET is_read = TRUE WHERE user_id = ?", userId);
    }

    @Override
    public Notification save(Notification n) {
        int id = insert("INSERT INTO notifications (user_id, message, is_read, created_at) VALUES (?,?,?,?)",
                n.getUserId(), n.getMessage(), n.isRead(), n.getCreatedAt());
        n.setId(id);
        return n;
    }

    @Override
    public void update(Notification n) {
        execute("UPDATE notifications SET message=?, is_read=? WHERE id=?", n.getMessage(), n.isRead(), n.getId());
    }

    @Override
    public boolean delete(int id) {
        return execute("DELETE FROM notifications WHERE id = ?", id) > 0;
    }
}
