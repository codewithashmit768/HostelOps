package com.hostelops.dao.jdbc;

import com.hostelops.dao.AnnouncementDao;
import com.hostelops.model.Announcement;
import com.hostelops.model.enums.AnnouncementType;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcAnnouncementDao extends JdbcDao<Announcement> implements AnnouncementDao {

    private static final String SELECT =
            "SELECT a.*, u.name AS poster_name FROM announcements a JOIN users u ON u.id = a.posted_by ";

    public JdbcAnnouncementDao(DBConnection db) {
        super(db);
    }

    @Override
    protected Announcement map(ResultSet rs) throws SQLException {
        Announcement a = new Announcement(rs.getString("title"), rs.getString("message"),
                AnnouncementType.valueOf(rs.getString("type")), rs.getInt("posted_by"), rs.getBoolean("pinned"));
        a.setId(rs.getInt("id"));
        a.setPostedByName(rs.getString("poster_name"));
        a.setCreatedAt(toDateTime(rs.getTimestamp("created_at")));
        return a;
    }

    @Override
    public Optional<Announcement> findById(int id) {
        return queryOne(SELECT + "WHERE a.id = ?", id);
    }

    @Override
    public List<Announcement> findAll() {
        return queryList(SELECT + "ORDER BY a.pinned DESC, a.created_at DESC");
    }

    @Override
    public List<Announcement> findRecent(int limit) {
        return queryList(SELECT + "ORDER BY a.pinned DESC, a.created_at DESC LIMIT ?", limit);
    }

    @Override
    public Announcement save(Announcement a) {
        int id = insert("INSERT INTO announcements (title, message, type, posted_by, pinned, created_at) "
                        + "VALUES (?,?,?,?,?,?)",
                a.getTitle(), a.getMessage(), a.getType(), a.getPostedBy(), a.isPinned(), a.getCreatedAt());
        a.setId(id);
        return a;
    }

    @Override
    public void update(Announcement a) {
        execute("UPDATE announcements SET title=?, message=?, type=?, pinned=? WHERE id=?",
                a.getTitle(), a.getMessage(), a.getType(), a.isPinned(), a.getId());
    }

    @Override
    public boolean delete(int id) {
        return execute("DELETE FROM announcements WHERE id = ?", id) > 0;
    }
}
