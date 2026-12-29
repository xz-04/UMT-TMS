package my.umt.tms.service;

import java.util.List;
import my.umt.tms.dto.*;
import my.umt.tms.model.*;
import my.umt.tms.repository.BookingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Marks this class as a Spring service component.
// Database operations within public methods are managed through transactions.
@Service
@Transactional
public class BookingService {

    // Repository and services required for booking management,
    // trip creation and sending notifications.
    private final BookingRepository bookings;
    private final TripService tripService;
    private final NotificationService notificationService;

    // Constructor injection for the required repository and services.
    public BookingService(BookingRepository bookings, TripService tripService,
            NotificationService notificationService) {
        this.bookings = bookings;
        this.tripService = tripService;
        this.notificationService = notificationService;
    }

    // Creates a new transport booking using the submitted booking details.
    public Booking create(User staff, BookingRequest r) {

        // Ensures that the trip end date and time are later than
        // the trip start date and time.
        if (!r.endDate().atTime(r.endTime()).isAfter(r.eventDate().atTime(r.startTime()))) {
            throw error(HttpStatus.BAD_REQUEST, "Trip end must be after trip start");
        }

        // Creates a new Booking entity.
        Booking b = new Booking();

        // Generates a unique booking ID.
        b.setBookingID(Ids.next("B"));

        // Associates the booking with the staff member who submitted it.
        b.setStaff(staff);

        // Stores the event name and additional event details.
        b.setEventName(r.eventName());
        b.setEventDetails(r.eventDetails());

        // Stores the trip dates and times.
        b.setEndDate(r.endDate());
        b.setEventDate(r.eventDate());
        b.setStartTime(r.startTime());
        b.setEndTime(r.endTime());

        // Stores the pickup location and destination.
        b.setPickupLocation(r.pickupLocation());
        b.setDestination(r.destination());

        // Stores the expected number of participants.
        b.setExpectedParticipants(r.expectedParticipants());

        // Saves the new booking record in the database.
        return bookings.save(b);
    }

    // Retrieves all bookings submitted by a specific staff member.
    public List<Booking> listOwn(User staff) {
        return bookings.findByStaff_StaffID(staff.getStaffID());
    }

    // Retrieves a booking belonging to the specified staff member.
    public Booking getOwn(User staff, String id) {

        // Searches for the booking using its ID.
        // Ensures that the booking belongs to the requesting staff member.
        // Returns NOT_FOUND if the booking does not exist or belongs to another user.
        return bookings.findById(id)
                .filter(b -> b.getStaff().getStaffID().equals(staff.getStaffID()))
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Booking not found"));
    }

    // Retrieves pending bookings submitted by staff from the PTj's department.
    public List<Booking> pendingForPtj(User ptj) {
        return bookings.findByBookingStatusAndStaff_Department(BookingStatus.PENDING, ptj.getDepartment());
    }

    // Retrieves all bookings submitted by staff from the PTj's department,
    // regardless of their current booking status.
    public List<Booking> forDepartment(User ptj) {
        return bookings.findByStaff_Department(ptj.getDepartment());
    }

    // Retrieves bookings that have passed the PTj review stage
    // and are relevant to the Transport Officer.
    public List<Booking> pendingForOfficer() {

        // Retrieves all booking records and filters them according to their status.
        // Includes PTj-approved bookings, approved bookings and bookings
        // rejected by the Transport Officer.
        return bookings.findAll().stream()
                .filter(b -> b.getBookingStatus() == BookingStatus.PTJ_APPROVED
                        || b.getBookingStatus() == BookingStatus.APPROVED
                        || (b.getRejectedBy() != null && b.getRejectedBy().getRole() == Role.TRANSPORT_OFFICER))
                .toList();
    }

    // Handles the PTj's approval or rejection of a booking.
    public Booking ptjReview(User ptj, String id, ReviewRequest r) {

        // Retrieves and locks the booking record to prevent simultaneous reviews.
        Booking b = lock(id);

        // Ensures that the booking belongs to the PTj's department.
        // Returns NOT_FOUND if the booking belongs to another department.
        if (!b.getStaff().getDepartment().equals(ptj.getDepartment())) {
            throw error(HttpStatus.NOT_FOUND, "Booking not found");
        }

        // Ensures that only bookings with PENDING status can be reviewed by PTj.
        requireStatus(b, BookingStatus.PENDING);

        // Updates the booking status based on the PTj's decision.
        if (r.approve()) {

            // Changes the status to PTJ_APPROVED so the Transport Officer
            // can perform the next review.
            b.setBookingStatus(BookingStatus.PTJ_APPROVED);
        } else {

            // Rejects the booking and records the rejection information.
            reject(b, ptj, "Pusat Tanggungjawab", r.reason());
        }

        // Returns the updated booking entity.
        return b;
    }

    // Handles the Transport Officer's final approval or rejection of a booking.
    public Booking officerReview(User officer, String id, ReviewRequest r) {

        // Retrieves and locks the booking record before processing the review.
        Booking b = lock(id);

        // Ensures that the booking has already been approved by PTj
        // and is waiting for the Transport Officer's review.
        requireStatus(b, BookingStatus.PTJ_APPROVED);

        // Processes the Transport Officer's decision.
        if (r.approve()) {

            // Updates the booking status to APPROVED.
            b.setBookingStatus(BookingStatus.APPROVED);

            // Creates a trip record based on the approved booking.
            tripService.createFrom(b);

            // Notifies the staff member that the booking has been approved.
            notificationService.send(b.getStaff(), "Approval",
                    "Booking " + b.getBookingID() + " has been approved");
        } else {

            // Rejects the booking and records the rejection information.
            reject(b, officer, "Transport Officer", r.reason());
        }

        // Returns the updated booking entity.
        return b;
    }

    // Handles booking rejection and sends a notification to the applicant.
    private void reject(Booking b, User reviewer, String roleName, String reason) {

        // Ensures that a rejection reason is provided.
        if (reason == null || reason.isBlank()) {
            throw error(HttpStatus.BAD_REQUEST, "Please state the rejection reason");
        }

        // Updates the booking status to REJECTED.
        b.setBookingStatus(BookingStatus.REJECTED);

        // Stores the rejection reason after removing unnecessary
        // whitespace at the beginning and end.
        b.setRejectionReason(reason.trim());

        // Records the user who rejected the booking.
        b.setRejectedBy(reviewer);

        // Sends a rejection notification to the staff member.
        // The notification includes the booking ID, reviewer's name,
        // reviewer's role and rejection reason.
        notificationService.send(b.getStaff(), "Rejection", "Booking " + b.getBookingID()
                + " rejected by " + reviewer.getName() + " (" + roleName + "): " + reason.trim());
    }

    // Retrieves and locks a booking record using its ID.
    // Returns NOT_FOUND if the booking does not exist.
    private Booking lock(String id) {
        return bookings.findForUpdate(id)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Booking not found"));
    }

    // Checks whether a booking has the expected status before allowing a review.
    private void requireStatus(Booking b, BookingStatus expected) {

        // Prevents a booking from being reviewed when its current status
        // does not match the required approval stage.
        if (b.getBookingStatus() != expected) {
            throw error(HttpStatus.CONFLICT, "Booking is not waiting for your review");
        }
    }

    // Creates a ResponseStatusException with the specified HTTP status
    // and error message.
    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}
