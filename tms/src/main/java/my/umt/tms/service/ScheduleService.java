
package my.umt.tms.service;

import java.time.*;
import java.util.*;
import my.umt.tms.model.*;
import my.umt.tms.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Marks this class as a Spring service component.
// @Transactional manages database operations within a transaction by default.
@Service
@Transactional
public class ScheduleService {

    // Represents a trip assigned to a driver in the schedule.
    public record Job(
            String tripID,
            String bookingID,
            String eventName,
            String route,
            LocalDateTime start,
            LocalDateTime end) {
    }

    // Represents a driver's leave record.
    public record Leave(
            String leaveID,
            LocalDate startDate,
            LocalDate endDate) {
    }

    // Represents a driver's complete schedule, including leave records and assigned
    // trips.
    public record DriverSchedule(
            String driverID,
            String name,
            List<Leave> leaves,
            List<Job> trips) {
    }

    // Repository for retrieving user and driver information.
    private final UserRepository users;

    // Repository for retrieving trip records.
    private final TripRepository trips;

    // Repository for saving and retrieving driver leave records.
    private final DriverLeaveRepository leaves;

    // Service used to send notifications to Transport Officers.
    private final NotificationService notifications;

    // Constructor injection for the required repositories and notification service.
    public ScheduleService(
            UserRepository users,
            TripRepository trips,
            DriverLeaveRepository leaves,
            NotificationService notifications) {
        this.users = users;
        this.trips = trips;
        this.leaves = leaves;
        this.notifications = notifications;
    }

    // Retrieves the schedules of all registered drivers.
    // Each schedule includes the driver's leave records and assigned trips.
    public List<DriverSchedule> schedules() {

        // Retrieves all trip records from the database.
        List<Trip> all = trips.findAll();

        // Retrieves all users with the DRIVER role and builds their schedules.
        return users.findByRole(Role.DRIVER).stream()
                .map(d -> new DriverSchedule(
                        d.getStaffID(),
                        d.getName(),

                        // Retrieves the driver's leave records and converts them into Leave objects.
                        leaves.findByDriver_StaffID(d.getStaffID()).stream()
                                .map(l -> new Leave(l.getLeaveID(), l.getStartDate(), l.getEndDate()))
                                .toList(),

                        // Filters trips assigned to the driver and converts them into Job objects.
                        all.stream()
                                .filter(t -> drives(t, d.getStaffID()))
                                .map(this::job)
                                .toList()))
                .toList();
    }

    // Records a driver's unavailability and returns the upcoming trips affected by
    // the leave.
    // Related to FR-036 and FR-038.
    public List<Job> markUnavailable(String driverID, Leave input) {

        // Finds the driver by staff ID and confirms that the user has the DRIVER role.
        // Returns an error if the driver cannot be found.
        User driver = users.findByRole(Role.DRIVER).stream()
                .filter(d -> d.getStaffID().equals(driverID))
                .findFirst()
                .orElseThrow(() -> error("Driver not found"));

        // Creates a new driver leave record.
        DriverLeave leave = new DriverLeave();

        // Generates a unique leave ID with the "L" prefix.
        leave.setLeaveID(Ids.next("L"));

        // Associates the leave record with the selected driver.
        leave.setDriver(driver);

        // Validates and sets the leave start and end dates.
        setDates(leave, input);

        // Saves the new leave record in the database.
        leaves.save(leave);

        // Finds upcoming trips affected by the leave and notifies Transport Officers.
        return affected(leave, Set.of());
    }

    // Updates an existing driver leave record and identifies affected upcoming
    // trips.
    public List<Job> updateLeave(String leaveID, Leave input) {

        // Retrieves the existing leave record using its ID.
        // Returns an error if the leave record does not exist.
        DriverLeave leave = leaves.findById(leaveID)
                .orElseThrow(() -> error("Leave record not found"));

        // Stores the IDs of trips that overlapped with the old leave dates.
        // These trips were already notified about previously.
        Set<String> notified = new HashSet<>();

        trips.findAll().stream()
                .filter(leave::overlaps)
                .forEach(t -> notified.add(t.getTripID()));

        // Validates and updates the leave start and end dates.
        setDates(leave, input);

        // Finds trips affected by the updated leave dates.
        // Trips already included in the notified set are not notified again.
        return affected(leave, notified);
    }

    // Validates and assigns the start and end dates of a leave record.
    private void setDates(DriverLeave leave, Leave input) {

        // Ensures that both leave dates are provided.
        if (input.startDate() == null || input.endDate() == null) {
            throw error("Start date and end date are required");
        }

        // Ensures that the end date is not earlier than the start date.
        if (input.endDate().isBefore(input.startDate())) {
            throw error("End date cannot be earlier than start date");
        }

        // Updates the leave period.
        leave.setStartDate(input.startDate());
        leave.setEndDate(input.endDate());
    }

    // Finds upcoming trips affected by a driver's leave
    // and sends notifications to all Transport Officers.
    private List<Job> affected(DriverLeave leave, Set<String> notified) {

        // Retrieves the driver associated with the leave record.
        User driver = leave.getDriver();

        // Finds trips assigned to the driver that overlap with the leave period
        // and have not yet ended.
        List<Trip> affected = trips.findAll().stream()
                .filter(t -> drives(t, driver.getStaffID())
                        && leave.overlaps(t)
                        && t.getEndDateTime().isAfter(LocalDateTime.now()))
                .toList();

        // Processes each affected trip.
        for (Trip t : affected) {

            // Skips trips that have already been notified.
            if (notified.contains(t.getTripID())) {
                continue;
            }

            // Sends an unavailability notification to every Transport Officer.
            for (User officer : users.findByRole(Role.TRANSPORT_OFFICER)) {
                notifications.send(
                        officer,
                        "Unavailable",
                        "Driver " + driver.getName() + " is unavailable for trip "
                                + t.getTripID() + " (booking " + t.getBooking().getBookingID() + ")");
            }
        }

        // Converts the affected trips into Job objects before returning them.
        return affected.stream()
                .map(this::job)
                .toList();
    }

    // Checks whether a trip is assigned to the specified driver.
    private boolean drives(Trip t, String driverID) {

        // Excludes cancelled trips and checks the driver's ID
        // against the drivers assigned to the trip.
        return t.getTripStatus() != TripStatus.CANCELLED
                && t.getAssignments().stream()
                        .anyMatch(a -> a.getDriver().getStaffID().equals(driverID));
    }

    // Converts a Trip entity into a Job object for schedule display.
    private Job job(Trip t) {

        // Retrieves the booking associated with the trip.
        Booking b = t.getBooking();

        // Creates a Job object containing the trip and booking information.
        return new Job(
                t.getTripID(),
                b.getBookingID(),
                b.getEventName(),
                b.getPickupLocation() + " → " + b.getDestination(),
                t.getStartDateTime(),
                t.getEndDateTime());
    }

    // Creates a BAD_REQUEST exception with the specified error message.
    private ResponseStatusException error(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
