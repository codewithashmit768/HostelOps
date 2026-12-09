package com.hostelops.dao;

import com.hostelops.model.LaundryBooking;
import com.hostelops.model.enums.LaundrySlot;

import java.time.LocalDate;
import java.util.List;

public interface BookingDao extends Repository<LaundryBooking> {

    List<LaundryBooking> findByStudent(int studentId);

    /** All bookings with from <= date <= to. */
    List<LaundryBooking> findBetween(LocalDate from, LocalDate to);

    /** Active (not cancelled / completed) bookings in one slot. */
    int countActiveInSlot(LocalDate date, LaundrySlot slot);
}
