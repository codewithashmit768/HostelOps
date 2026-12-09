package com.hostelops.dao.jdbc;

import com.hostelops.dao.ComplaintDao;
import com.hostelops.exception.DataAccessException;
import com.hostelops.model.Complaint;
import com.hostelops.model.ComplaintUpdate;
import com.hostelops.model.enums.Category;
import com.hostelops.model.enums.ComplaintStatus;
import com.hostelops.model.enums.Priority;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JdbcComplaintDao extends JdbcDao<Complaint> implements ComplaintDao {

    /** JOIN brings in the student's and the assigned staff member's names. */
    private static final String SELECT =
            "SELECT c.*, s.name AS student_name, a.name AS assignee_name "
                    + "FROM complaints c "
                    + "JOIN users s ON s.id = c.student_id "
                    + "LEFT JOIN users a ON a.id = c.assigned_to ";

    public JdbcComplaintDao(DBConnection db) {
        super(db);
    }

    @Override
    protected Complaint map(ResultSet rs) throws SQLException {
        Complaint c = new Complaint(rs.getInt("student_id"), rs.getString("title"),
                rs.getString("description"), Category.valueOf(rs.getString("category")),
                Priority.valueOf(rs.getString("priority")), rs.getString("room_no"));
        c.setId(rs.getInt("id"));
        c.setStatus(ComplaintStatus.valueOf(rs.getString("status")));
        c.setAssignedTo(nullableInt(rs, "assigned_to"));
        c.setStudentName(rs.getString("student_name"));
        c.setAssignedToName(rs.getString("assignee_name"));
        c.setEscalated(rs.getBoolean("escalated"));
        c.setRemarks(rs.getString("remarks"));
        c.setRating(nullableInt(rs, "rating"));
        c.setFeedback(rs.getString("feedback"));
        c.setCreatedAt(toDateTime(rs.getTimestamp("created_at")));
        c.setUpdatedAt(toDateTime(rs.getTimestamp("updated_at")));
        c.setResolvedAt(toDateTime(rs.getTimestamp("resolved_at")));
        return c;
    }

    @Override
    public Optional<Complaint> findById(int id) {
        return queryOne(SELECT + "WHERE c.id = ?", id);
    }

    @Override
    public List<Complaint> findAll() {
        return queryList(SELECT + "ORDER BY c.created_at DESC");
    }

    @Override
    public List<Complaint> findByStudent(int studentId) {
        return queryList(SELECT + "WHERE c.student_id = ? ORDER BY c.created_at DESC", studentId);
    }

    @Override
    public List<Complaint> findByAssignee(int staffId) {
        return queryList(SELECT + "WHERE c.assigned_to = ? ORDER BY c.updated_at DESC", staffId);
    }

    @Override
    public List<Complaint> findActive() {
        return queryList(SELECT + "WHERE c.status IN ('OPEN','ASSIGNED','IN_PROGRESS') ORDER BY c.created_at");
    }

    @Override
    public Complaint save(Complaint c) {
        int id = insert("INSERT INTO complaints (student_id, title, description, category, priority, status, "
                        + "room_no, assigned_to, escalated, created_at, updated_at) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                c.getStudentId(), c.getTitle(), c.getDescription(), c.getCategory(), c.getPriority(),
                c.getStatus(), c.getRoomNo(), c.getAssignedTo(), c.isEscalated(),
                c.getCreatedAt(), c.getUpdatedAt());
        c.setId(id);
        return c;
    }

    @Override
    public void update(Complaint c) {
        execute("UPDATE complaints SET title=?, description=?, category=?, priority=?, status=?, room_no=?, "
                        + "assigned_to=?, escalated=?, remarks=?, rating=?, feedback=?, updated_at=?, resolved_at=? "
                        + "WHERE id=?",
                c.getTitle(), c.getDescription(), c.getCategory(), c.getPriority(), c.getStatus(),
                c.getRoomNo(), c.getAssignedTo(), c.isEscalated(), c.getRemarks(), c.getRating(),
                c.getFeedback(), c.getUpdatedAt(), c.getResolvedAt(), c.getId());
    }

    @Override
    public boolean delete(int id) {
        return execute("DELETE FROM complaints WHERE id = ?", id) > 0;
    }

    @Override
    public int count() {
        return queryInt("SELECT COUNT(*) FROM complaints");
    }

    // ----- complaint history -----

    @Override
    public void addUpdate(ComplaintUpdate u) {
        int id = insert("INSERT INTO complaint_updates (complaint_id, status, note, updated_by, created_at) "
                        + "VALUES (?,?,?,?,?)",
                u.getComplaintId(), u.getStatus(), u.getNote(), u.getUpdatedBy(), u.getCreatedAt());
        u.setId(id);
    }

    @Override
    public List<ComplaintUpdate> findUpdates(int complaintId) {
        String sql = "SELECT cu.*, u.name AS by_name FROM complaint_updates cu "
                + "LEFT JOIN users u ON u.id = cu.updated_by WHERE cu.complaint_id = ? ORDER BY cu.created_at, cu.id";
        List<ComplaintUpdate> list = new ArrayList<>();
        try (Connection con = db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ComplaintUpdate cu = new ComplaintUpdate(rs.getInt("complaint_id"),
                            ComplaintStatus.valueOf(rs.getString("status")), rs.getString("note"),
                            nullableInt(rs, "updated_by"));
                    cu.setId(rs.getInt("id"));
                    cu.setUpdatedByName(rs.getString("by_name"));
                    cu.setCreatedAt(toDateTime(rs.getTimestamp("created_at")));
                    list.add(cu);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load complaint history", e);
        }
        return list;
    }

    // ----- aggregate queries for reports -----

    @Override
    public Map<String, Integer> countByCategory() {
        return groupCount("SELECT category, COUNT(*) FROM complaints GROUP BY category ORDER BY COUNT(*) DESC");
    }

    @Override
    public Map<String, Integer> countByStatus() {
        return groupCount("SELECT status, COUNT(*) FROM complaints GROUP BY status");
    }

    private Map<String, Integer> groupCount(String sql) {
        Map<String, Integer> result = new LinkedHashMap<>();
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString(1), rs.getInt(2));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Report query failed", e);
        }
        return result;
    }
}
