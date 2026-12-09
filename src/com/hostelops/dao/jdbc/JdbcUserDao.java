package com.hostelops.dao.jdbc;

import com.hostelops.dao.UserDao;
import com.hostelops.model.MaintenanceStaff;
import com.hostelops.model.Student;
import com.hostelops.model.User;
import com.hostelops.model.Warden;
import com.hostelops.model.enums.Category;
import com.hostelops.model.enums.Role;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcUserDao extends JdbcDao<User> implements UserDao {

    public JdbcUserDao(DBConnection db) {
        super(db);
    }

    /** Builds the correct subclass from the role column (polymorphism). */
    @Override
    protected User map(ResultSet rs) throws SQLException {
        Role role = Role.valueOf(rs.getString("role"));
        User user;
        switch (role) {
            case STUDENT -> user = new Student(rs.getString("name"), rs.getString("email"),
                    rs.getString("phone"), rs.getString("room_no"), rs.getString("block"));
            case STAFF -> {
                String spec = rs.getString("specialization");
                user = new MaintenanceStaff(rs.getString("name"), rs.getString("email"),
                        rs.getString("phone"), spec == null ? null : Category.valueOf(spec));
            }
            default -> user = new Warden(rs.getString("name"), rs.getString("email"), rs.getString("phone"));
        }
        user.setId(rs.getInt("id"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setActive(rs.getBoolean("active"));
        user.setCreatedAt(toDateTime(rs.getTimestamp("created_at")));
        return user;
    }

    @Override
    public Optional<User> findById(int id) {
        return queryOne("SELECT * FROM users WHERE id = ?", id);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return queryOne("SELECT * FROM users WHERE LOWER(email) = LOWER(?)", email);
    }

    @Override
    public List<User> findByRole(Role role) {
        return queryList("SELECT * FROM users WHERE role = ? ORDER BY name", role);
    }

    @Override
    public List<User> findAll() {
        return queryList("SELECT * FROM users ORDER BY role, name");
    }

    @Override
    public User save(User u) {
        String room = null, block = null;
        Category spec = null;
        if (u instanceof Student s) {
            room = s.getRoomNo();
            block = s.getBlock();
        } else if (u instanceof MaintenanceStaff m) {
            spec = m.getSpecialization();
        }
        int id = insert("INSERT INTO users (name, email, password_hash, phone, role, room_no, block, "
                        + "specialization, active, created_at) VALUES (?,?,?,?,?,?,?,?,?,?)",
                u.getName(), u.getEmail(), u.getPasswordHash(), u.getPhone(), u.getRole(),
                room, block, spec, u.isActive(), u.getCreatedAt());
        u.setId(id);
        return u;
    }

    @Override
    public void update(User u) {
        String room = u instanceof Student s ? s.getRoomNo() : null;
        String block = u instanceof Student s ? s.getBlock() : null;
        Category spec = u instanceof MaintenanceStaff m ? m.getSpecialization() : null;
        execute("UPDATE users SET name=?, email=?, password_hash=?, phone=?, room_no=?, block=?, "
                        + "specialization=?, active=? WHERE id=?",
                u.getName(), u.getEmail(), u.getPasswordHash(), u.getPhone(), room, block, spec,
                u.isActive(), u.getId());
    }

    @Override
    public boolean delete(int id) {
        return execute("DELETE FROM users WHERE id = ?", id) > 0;
    }

    @Override
    public int count() {
        return queryInt("SELECT COUNT(*) FROM users");
    }
}
