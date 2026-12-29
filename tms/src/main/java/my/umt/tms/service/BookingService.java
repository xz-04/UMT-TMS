package my.umt.tms.service;

import java.util.List;
import my.umt.tms.dto.*;
import my.umt.tms.model.*;
import my.umt.tms.repository.BookingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class BookingService {
    private final BookingRepository bookings;
    private final TripService tripService;
    private final NotificationService notificationService;

    public BookingService(BookingRepository bookings, TripService tripService,
            NotificationService notificationService) {
        this.bookings = bookings;
        this.tripService = tripService;
        this.notificationService = notificationService;
    }

    public Booking create(User staff, BookingRequest r) {
        if (!r.endDate().atTime(r.endTime()).isAfter(r.eventDate().atTime(r.startTime()))) {
            throw error(HttpStatus.BAD_REQUEST, "Trip end must be after trip start");
        }
        Booking b = new Booking();
        b.setBookingID(Ids.next("B"));
        b.setStaff(staff);
        b.setEventName(r.eventName());
        b.setEventDetails(r.eventDetails());
        b.setEndDate(r.endDate());
        b.setEventDate(r.eventDate());
        b.setStartTime(r.startTime());
        b.setEndTime(r.endTime());
        b.setPickupLocation(r.pickupLocation());
        b.setDestination(r.destination());
        b.setExpectedParticipants(r.expectedParticipants());
        return bookings.save(b);
    }

    public List<Booking> listOwn(User staff) {
        return bookings.findByStaff_StaffID(staff.getStaffID());
    }

    public Booking getOwn(User staff, String id) {
        return bookings.findById(id)
                .filter(b -> b.getStaff().getStaffID().equals(staff.getStaffID()))
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Booking not found"));
    }

    public List<Booking> pendingForPtj(User ptj) {
        return bookings.findByBookingStatusAndStaff_Department(BookingStatus.PENDING, ptj.getDepartment());
    }

    public List<Booking> forDepartment(User ptj) {
        return bookings.findByStaff_Department(ptj.getDepartment());
    }

    public List<Booking> pendingForOfficer() {
        // Everything that passed Pusat Tanggungjawab: waiting, approved, or rejected by the officer
        return bookings.findAll().stream()
                .filter(b -> b.getBookingStatus() == BookingStatus.PTJ_APPROVED
                        || b.getBookingStatus() == BookingStatus.APPROVED
                        || (b.getRejectedBy() != null && b.getRejectedBy().getRole() == Role.TRANSPORT_OFFICER))
                .toList();
    }

    public Booking ptjReview(User ptj, String id, ReviewRequest r) {
        Booking b = lock(id);
        if (!b.getStaff().getDepartment().equals(ptj.getDepartment())) {
            throw error(HttpStatus.NOT_FOUND, "Booking not found");
        }
        requireStatus(b, BookingStatus.PENDING);
        if (r.approve()) {
            b.setBookingStatus(BookingStatus.PTJ_APPROVED);
        } else {
            reject(b, ptj, "Pusat Tanggungjawab", r.reason());
        }
        return b;
    }

    public Booking officerReview(User officer, String id, ReviewRequest r) {
        Booking b = lock(id);
        requireStatus(b, BookingStatus.PTJ_APPROVED);
        if (r.approve()) {
            b.setBookingStatus(BookingStatus.APPROVED);
            tripService.createFrom(b);
            notificationService.send(b.getStaff(), "Approval",
                    "Booking " + b.getBookingID() + " has been approved");
        } else {
            reject(b, officer, "Transport Officer", r.reason());
        }
        return b;
    }

    private void reject(Booking b, User reviewer, String roleName, String reason) {
        if (reason == null || reason.isBlank()) {
            throw error(HttpStatus.BAD_REQUEST, "Please state the rejection reason");
        }
        b.setBookingStatus(BookingStatus.REJECTED);
        b.setRejectionReason(reason.trim());
        b.setRejectedBy(reviewer);
        notificationService.send(b.getStaff(), "Rejection", "Booking " + b.getBookingID()
                + " rejected by " + reviewer.getName() + " (" + roleName + "): " + reason.trim());
    }

    private Booking lock(String id) {
        return bookings.findForUpdate(id)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Booking not found"));
    }

    private void requireStatus(Booking b, BookingStatus expected) {
        if (b.getBookingStatus() != expected) {
            throw error(HttpStatus.CONFLICT, "Booking is not waiting for your review");
        }
    }

    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}