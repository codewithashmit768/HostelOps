package com.hostelops.service;

import com.hostelops.dao.BookingDao;
import com.hostelops.exception.AccessDeniedException;
import com.hostelops.exception.HostelException;
import com.hostelops.exception.NotFoundException;
import com.hostelops.exception.SlotUnavailableException;
import com.hostelops.exception.ValidationException;
import com.hostelops.model.LaundryBooking;
import com.hostelops.model.User;
import com.hostelops.model.enums.BookingStatus;
import com.hostelops.model.enums.LaundrySlot;
import com.hostelops.model.enums.Role;
import com.hostelops.model.enums.ServiceType;
import com.hostelops.util.ActivityLogger;
import com.hostelops.util.Validator;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Laundry slot booking (like the weekly booking grid of a laundry room). */
public class BookingService {

    public static final int MAX_ACTIVE_BOOKINGS = 3;
    public static final int BOOKING_WINDOW_DAYS = 14;

    private final BookingDao bookings;
    private final NotificationService notifier;

    public BookingService(BookingDao bookings, NotificationService notifier) {
        this.bookings = bookings;
        this.notifier = notifier;
    }

    /**
     * Builds the 7-day x 5-slot grid for the week containing 'anyDay'.
     * Each cell says how many machines are free and whether the student
     * already holds that slot.
     */
    public Map<String, Object> week(User actor, LocalDate anyDay) {
        LocalDate monday = anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);
        List<LaundryBooking> inWeek = bookings.findBetween(monday, sunday);
        LocalDateTime now = LocalDateTime.now();

        List<Map<String, Object>> days = new ArrayList<>();
        for (int d = 0; d < 7; d++) {
            LocalDate date = monday.plusDays(d);
            List<Map<String, Object>> slots = new ArrayList<>();
            for (LaundrySlot slot : LaundrySlot.values()) {
                int used = 0;
                Integer mine = null;
                for (LaundryBooking b : inWeek) {
                    if (b.getBookingDate().equals(date) && b.getSlot() == slot && b.getStatus().isActive()) {
                        used++;
                        if (b.getStudentId() == actor.getId()) {
                            mine = b.getId();
                        }
                    }
                }
                Map<String, Object> cell = new LinkedHashMap<>();
                cell.put("slot", slot.name());
                cell.put("label", slot.getLabel());
                cell.put("booked", used);
                cell.put("free", LaundrySlot.CAPACITY - used);
                cell.put("past", !date.atTime(slot.getStart()).isAfter(now));
                cell.put("myBookingId", mine);
                slots.add(cell);
            }
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("date", date);
            day.put("day", date.getDayOfWeek().name());
            day.put("slots", slots);
            days.add(day);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("weekStart", monday);
        result.put("weekEnd", sunday);
        result.put("capacity", LaundrySlot.CAPACITY);
        result.put("days", days);
        return result;
    }

    /** synchronized: check-then-insert must be atomic, otherwise two
     *  students clicking at once could overbook the last machine. */
    public synchronized LaundryBooking book(User actor, String date, String slot, String serviceType)
            throws HostelException {
        if (actor.getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only students can book laundry slots");
        }
        LocalDate day = parseDate(date);
        LaundrySlot s = Validator.enumValue("slot", slot, LaundrySlot.class);
        ServiceType type = (serviceType == null || serviceType.isBlank())
                ? ServiceType.SELF_WASH : Validator.enumValue("service type", serviceType, ServiceType.class);

        if (!day.atTime(s.getStart()).isAfter(LocalDateTime.now())) {
            throw new SlotUnavailableException("This slot has already started or is in the past");
        }
        if (day.isAfter(LocalDate.now().plusDays(BOOKING_WINDOW_DAYS))) {
            throw new SlotUnavailableException("You can book at most " + BOOKING_WINDOW_DAYS + " days ahead");
        }
        List<LaundryBooking> mine = bookings.findByStudent(actor.getId());
        boolean duplicate = mine.stream().anyMatch(b -> b.getStatus().isActive()
                && b.getBookingDate().equals(day) && b.getSlot() == s);
        if (duplicate) {
            throw new SlotUnavailableException("You already booked this slot");
        }
        long active = mine.stream().filter(b -> b.getStatus() == BookingStatus.BOOKED
                && !b.getBookingDate().isBefore(LocalDate.now())).count();
        if (active >= MAX_ACTIVE_BOOKINGS) {
            throw new SlotUnavailableException("Limit reached: max " + MAX_ACTIVE_BOOKINGS
                    + " upcoming bookings per student. Cancel one first.");
        }
        if (bookings.countActiveInSlot(day, s) >= LaundrySlot.CAPACITY) {
            throw new SlotUnavailableException("All " + LaundrySlot.CAPACITY + " machines are booked for "
                    + s.getLabel() + " on " + day);
        }

        LaundryBooking b = new LaundryBooking(actor.getId(), day, s, type);
        bookings.save(b);
        String extra = type == ServiceType.PICKUP_DELIVERY ? " Clothes will be delivered by " + b.getDueAt().toLocalDate() : "";
        notifier.notify(actor.getId(), "Laundry booked: " + day + ", " + s.getLabel() + "." + extra);
        ActivityLogger.log(actor.getName(), "BOOKED laundry " + day + " " + s.getLabel() + " (" + type + ")");
        return b;
    }

    public synchronized LaundryBooking cancel(User actor, int id) throws HostelException {
        LaundryBooking b = bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking", id));
        if (actor.getRole() == Role.STUDENT && b.getStudentId() != actor.getId()) {
            throw new AccessDeniedException("You can cancel only your own bookings");
        }
        if (actor.getRole() == Role.STAFF) {
            throw new AccessDeniedException("Staff cannot cancel bookings");
        }
        if (b.getStatus() != BookingStatus.BOOKED) {
            throw new ValidationException("status", "Only BOOKED slots can be cancelled");
        }
        b.setStatus(BookingStatus.CANCELLED);
        b.touch();
        bookings.update(b);
        if (actor.getRole() == Role.WARDEN) {
            notifier.notify(b.getStudentId(), "Your laundry booking on " + b.getBookingDate() + " was cancelled by the warden");
        }
        ActivityLogger.log(actor.getName(), "CANCELLED booking #" + id);
        return b;
    }

    /** Warden moves a pickup through PICKED_UP -> DELIVERED, or marks COMPLETED. */
    public synchronized LaundryBooking updateStatus(User actor, int id, String status) throws HostelException {
        if (actor.getRole() != Role.WARDEN) {
            throw new AccessDeniedException("Only the warden can update laundry status");
        }
        BookingStatus target = Validator.enumValue("status", status, BookingStatus.class);
        LaundryBooking b = bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking", id));
        if (b.getStatus() == BookingStatus.CANCELLED || b.getStatus() == BookingStatus.COMPLETED
                || b.getStatus() == BookingStatus.DELIVERED) {
            throw new ValidationException("status", "This booking is already finished");
        }
        b.setStatus(target);
        b.touch();
        bookings.update(b);
        notifier.notify(b.getStudentId(), "Laundry #" + id + ": " + target.name().replace('_', ' ').toLowerCase());
        ActivityLogger.log(actor.getName(), "LAUNDRY #" + id + " -> " + target);
        return b;
    }

    public List<LaundryBooking> mine(User actor) {
        return bookings.findByStudent(actor.getId());
    }

    public List<LaundryBooking> between(LocalDate from, LocalDate to) {
        return bookings.findBetween(from, to);
    }

    public List<LaundryBooking> all() {
        return bookings.findAll();
    }

    private static LocalDate parseDate(String date) throws ValidationException {
        try {
            return LocalDate.parse(Validator.require("date", date));
        } catch (DateTimeParseException e) {
            throw new ValidationException("date", "Date must be in YYYY-MM-DD format");
        }
    }
}
