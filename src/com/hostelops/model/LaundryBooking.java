package com.hostelops.model;

import com.hostelops.model.enums.BookingStatus;
import com.hostelops.model.enums.LaundrySlot;
import com.hostelops.model.enums.ServiceType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public class LaundryBooking extends ServiceRequest implements Exportable {

    public static final String CSV_HEADER = "ID,Student,Room,Date,Slot,Service,Status";

    private LocalDate bookingDate;
    private LaundrySlot slot;
    private ServiceType serviceType = ServiceType.SELF_WASH;
    private BookingStatus status = BookingStatus.BOOKED;
    private String roomNo;    // display only

    public LaundryBooking() {
        super();
    }

    public LaundryBooking(int studentId, LocalDate bookingDate, LaundrySlot slot, ServiceType serviceType) {
        super(studentId);
        this.bookingDate = bookingDate;
        this.slot = slot;
        this.serviceType = serviceType;
    }

    @Override
    public String getTypeLabel() {
        return "Laundry";
    }

    /** Self wash ends with the slot; pickup and delivery comes back next day. */
    @Override
    public LocalDateTime getDueAt() {
        LocalDateTime slotEnd = bookingDate.atTime(slot.getEnd());
        return serviceType == ServiceType.PICKUP_DELIVERY ? slotEnd.plusDays(1) : slotEnd;
    }

    @Override
    public boolean isOpen() {
        return status.isActive();
    }

    public LocalDateTime getSlotStart() {
        return bookingDate.atTime(slot.getStart());
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = super.toMap();
        m.put("bookingDate", bookingDate);
        m.put("slot", slot.name());
        m.put("slotLabel", slot.getLabel());
        m.put("serviceType", serviceType.name());
        m.put("serviceLabel", serviceType.getLabel());
        m.put("status", status.name());
        m.put("roomNo", roomNo);
        m.put("deliveryBy", serviceType == ServiceType.PICKUP_DELIVERY ? getDueAt() : null);
        return m;
    }

    @Override
    public String toCsvRow() {
        return String.join(",", Exportable.csv(getId()), Exportable.csv(getStudentName()),
                Exportable.csv(roomNo), Exportable.csv(bookingDate), Exportable.csv(slot.getLabel()),
                Exportable.csv(serviceType.getLabel()), Exportable.csv(status));
    }

    public LocalDate getBookingDate() { return bookingDate; }

    public void setBookingDate(LocalDate bookingDate) { this.bookingDate = bookingDate; }

    public LaundrySlot getSlot() { return slot; }

    public void setSlot(LaundrySlot slot) { this.slot = slot; }

    public ServiceType getServiceType() { return serviceType; }

    public void setServiceType(ServiceType serviceType) { this.serviceType = serviceType; }

    public BookingStatus getStatus() { return status; }

    public void setStatus(BookingStatus status) { this.status = status; }

    public String getRoomNo() { return roomNo; }

    public void setRoomNo(String roomNo) { this.roomNo = roomNo; }
}
