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

@Service
public class TripService {
    private final TripRepository trips;
    private final UserRepository users;
    private final NotificationService notifications;

    public TripService(TripRepository trips, UserRepository users, NotificationService notifications) {
        this.trips = trips;
        this.users = users;
        this.notifications = notifications;
    }

    public void createFrom(Booking booking) {
        Trip trip = new Trip();
        trip.setTripID(Ids.next("R"));
        trip.setBooking(booking);
        trip.setStartDateTime(booking.getEventDate().atTime(booking.getStartTime()));
        trip.setEndDateTime(booking.getEndDate().atTime(booking.getEndTime()));
        trips.save(trip);
    }

    public Trip getOwn(String bookingID, User staff) {
        return trips.findByBooking_BookingID(bookingID)
                .filter(t -> t.getBooking().getStaff().getStaffID().equals(staff.getStaffID()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
    }

    @Transactional
    public Trip cancel(String bookingID, User staff) {
        Trip trip = getOwn(bookingID, staff);
        if (trip.getTripStatus() == TripStatus.CANCELLED) {
            throw error("Trip is already cancelled");
        }
        if (!trip.getStartDateTime().toLocalDate().isAfter(LocalDate.now())) {
            throw error("Cancellation is no longer allowed on or after the trip day");
        }
        trip.setTripStatus(TripStatus.CANCELLED);
        for (User officer : users.findByRole(Role.TRANSPORT_OFFICER)) {
            notifications.send(officer, "Cancellation",
                    "Trip " + trip.getTripID() + " (booking " + bookingID + ") on "
                            + trip.getStartDateTime().toLocalDate() + " was cancelled by " + staff.getName());
        }
        return trips.save(trip);
    }

    @Transactional
    public Trip submitActualParticipants(String bookingID, User staff, int count) {
        Trip trip = getOwn(bookingID, staff);
        if (trip.getTripStatus() == TripStatus.CANCELLED) {
            throw error("Trip was cancelled");
        }
        if (!trip.getStartDateTime().isAfter(LocalDateTime.now())) {
            throw error("Participants must be submitted before the trip starts");
        }
        trip.setActualParticipants(count);
        trip.setParticipantsSubmittedAt(LocalDateTime.now());
        for (User officer : users.findByRole(Role.TRANSPORT_OFFICER)) {
            notifications.send(officer, "Participants", staff.getName() + " submitted participants for booking "
                    + bookingID + " (trip " + trip.getTripID() + "): expected "
                    + trip.getBooking().getExpectedParticipants() + ", actual " + count);
        }
        return trips.save(trip);
    }

    private ResponseStatusException error(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}