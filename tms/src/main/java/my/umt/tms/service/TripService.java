package my.umt.tms.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import my.umt.tms.model.*;
import my.umt.tms.repository.TripRepository;
import my.umt.tms.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Marks this class as a Spring service component.
// It contains the business logic for managing trips.
@Service
public class TripService {

    // Repository used to save and retrieve trip records.
    private final TripRepository trips;

    // Repository used to retrieve users based on their roles.
    private final UserRepository users;

    // Service used to send notifications to relevant users.
    private final NotificationService notifications;

    // Constructor injection for the required repositories and notification service.
    public TripService(
            TripRepository trips,
            UserRepository users,
            NotificationService notifications) {
        this.trips = trips;
        this.users = users;
        this.notifications = notifications;
    }

    // Creates a new trip using the details from an approved booking.
    public void createFrom(Booking booking) {

        // Creates a new Trip object.
        Trip trip = new Trip();

        // Generates a unique trip ID with the "R" prefix.
        trip.setTripID(Ids.next("R"));

        // Associates the trip with its original booking.
        trip.setBooking(booking);

        // Combines the booking event date and start time
        // to create the trip start date and time.
        trip.setStartDateTime(booking.getEventDate().atTime(booking.getStartTime()));

        // Combines the booking end date and end time
        // to create the trip end date and time.
        trip.setEndDateTime(booking.getEndDate().atTime(booking.getEndTime()));

        // Saves the new trip record in the database.
        trips.save(trip);
    }

    // Retrieves a trip associated with a booking,
    // ensuring that it belongs to the specified staff member.
    public Trip getOwn(String bookingID, User staff) {

        return trips.findByBooking_BookingID(bookingID)

                // Checks whether the booking belongs to the specified staff member.
                .filter(t -> t.getBooking().getStaff().getStaffID().equals(staff.getStaffID()))

                // Returns an error if the trip does not exist
                // or does not belong to the specified staff member.
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Trip not found"));
    }

    // Cancels an approved trip before its scheduled trip date.
    // @Transactional ensures that database changes are handled within a
    // transaction.
    @Transactional
    public Trip cancel(String bookingID, User staff) {

        // Retrieves the trip and verifies that it belongs to the staff member.
        Trip trip = getOwn(bookingID, staff);

        // Prevents cancellation if the trip has already been cancelled.
        if (trip.getTripStatus() == TripStatus.CANCELLED) {
            throw error("Trip is already cancelled");
        }

        // Checks whether the trip date is after the current date.
        // Cancellation is not allowed on or after the trip day.
        if (!trip.getStartDateTime().toLocalDate().isAfter(LocalDate.now())) {
            throw error("Cancellation is no longer allowed on or after the trip day");
        }

        // Updates the trip status to CANCELLED.
        trip.setTripStatus(TripStatus.CANCELLED);

        // Sends a cancellation notification to all Transport Officers.
        for (User officer : users.findByRole(Role.TRANSPORT_OFFICER)) {
            notifications.send(
                    officer,
                    "Cancellation",
                    "Trip " + trip.getTripID() + " (booking " + bookingID + ") on "
                            + trip.getStartDateTime().toLocalDate() + " was cancelled by " + staff.getName());
        }

        // Saves the updated trip record and returns it.
        return trips.save(trip);
    }

    // Records the actual number of participants submitted by the staff member.
    @Transactional
    public Trip submitActualParticipants(String bookingID, User staff, int count) {

        // Retrieves the trip and verifies that it belongs to the staff member.
        Trip trip = getOwn(bookingID, staff);

        // Prevents participant submission for cancelled trips.
        if (trip.getTripStatus() == TripStatus.CANCELLED) {
            throw error("Trip was cancelled");
        }

        // Ensures that the actual participant count is submitted before the trip
        // starts.
        if (!trip.getStartDateTime().isAfter(LocalDateTime.now())) {
            throw error("Participants must be submitted before the trip starts");
        }

        // Updates the trip with the actual number of participants.
        trip.setActualParticipants(count);

        // Records the date and time when the participant count is submitted.
        trip.setParticipantsSubmittedAt(LocalDateTime.now());

        // Sends a notification to all Transport Officers
        // containing the expected and actual participant counts.
        for (User officer : users.findByRole(Role.TRANSPORT_OFFICER)) {
            notifications.send(
                    officer,
                    "Participants",
                    staff.getName() + " submitted participants for booking "
                            + bookingID + " (trip " + trip.getTripID() + "): expected "
                            + trip.getBooking().getExpectedParticipants() + ", actual " + count);
        }

        // Saves the updated trip record and returns it.
        return trips.save(trip);
    }

    // Creates a BAD_REQUEST exception with the specified error message.
    private ResponseStatusException error(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
