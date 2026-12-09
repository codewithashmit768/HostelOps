package com.hostelops.dao.jdbc;

import com.hostelops.dao.BookingDao;
import com.hostelops.model.LaundryBooking;
import com.hostelops.model.enums.BookingStatus;
import com.hostelops.model.enums.LaundrySlot;
import com.hostelops.model.enums.ServiceType;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class JdbcBookingDao extends JdbcDao<LaundryBooking> implements BookingDao {

    private static final String SELECT =
            "SELECT b.*, u.name AS student_name, u.room_no AS student_room "
                    + "FROM laundry_bookings b JOIN users u ON u.id = b.student_id ";

    public JdbcBookingDao(DBConnection db) {
        super(db);
    }

    @Override
    protected LaundryBooking map(ResultSet rs) throws SQLException {
        LaundryBooking b = new LaundryBooking(rs.getInt("student_id"),
                rs.getDate("booking_date").toLocalDate(),
                LaundrySlot.valueOf(rs.getString("slot")),
                ServiceType.valueOf(rs.getString("service_type")));
        b.setId(rs.getInt("id"));
        b.setStatus(BookingStatus.valueOf(rs.getString("status")));
        b.setStudentName(rs.getString("student_name"));
        b.setRoomNo(rs.getString("student_room"));
        b.setCreatedAt(toDateTime(rs.getTimestamp("created_at")));
        b.setUpdatedAt(toDateTime(rs.getTimestamp("updated_at")));
        return b;
    }

    @Override
    public Optional<LaundryBooking> findById(int id) {
        return queryOne(SELECT + "WHERE b.id = ?", id);
    }

    @Override
    public List<LaundryBooking> findAll() {
        return queryList(SELECT + "ORDER BY b.booking_date DESC, b.slot");
    }

    @Override
    public List<LaundryBooking> findByStudent(int studentId) {
        return queryList(SELECT + "WHERE b.student_id = ? ORDER BY b.booking_date DESC, b.slot", studentId);
    }

    @Override
    public List<LaundryBooking> findBetween(LocalDate from, LocalDate to) {
        return queryList(SELECT + "WHERE b.booking_date BETWEEN ? AND ? ORDER BY b.booking_date, b.slot", from, to);
    }

    @Override
    public int countActiveInSlot(LocalDate date, LaundrySlot slot) {
        return queryInt("SELECT COUNT(*) FROM laundry_bookings WHERE booking_date = ? AND slot = ? "
                + "AND status IN ('BOOKED','PICKED_UP')", date, slot);
    }

    @Override
    public LaundryBooking save(LaundryBooking b) {
        int id = insert("INSERT INTO laundry_bookings (student_id, booking_date, slot, service_type, status, "
                        + "created_at, updated_at) VALUES (?,?,?,?,?,?,?)",
                b.getStudentId(), b.getBookingDate(), b.getSlot(), b.getServiceType(), b.getStatus(),
                b.getCreatedAt(), b.getUpdatedAt());
        b.setId(id);
        return b;
    }

    @Override
    public void update(LaundryBooking b) {
        execute("UPDATE laundry_bookings SET booking_date=?, slot=?, service_type=?, status=?, updated_at=? "
                        + "WHERE id=?",
                b.getBookingDate(), b.getSlot(), b.getServiceType(), b.getStatus(), b.getUpdatedAt(), b.getId());
    }

    @Override
    public boolean delete(int id) {
        return execute("DELETE FROM laundry_bookings WHERE id = ?", id) > 0;
    }
}
