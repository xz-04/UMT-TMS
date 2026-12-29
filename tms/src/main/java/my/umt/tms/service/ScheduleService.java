package my.umt.tms.service;

import java.time.*;
import java.util.*;
import my.umt.tms.model.*;
import my.umt.tms.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class ScheduleService {
    public record Job(String tripID, String bookingID, String eventName, String route, LocalDateTime start,
            LocalDateTime end) {
    }

    public record Leave(String leaveID, LocalDate startDate, LocalDate endDate) {
    }

    public record DriverSchedule(String driverID, String name, List<Leave> leaves, List<Job> trips) {
    }

    private final UserRepository users;
    private final TripRepository trips;
    private final DriverLeaveRepository leaves;
    private final NotificationService notifications;

    public ScheduleService(UserRepository users, TripRepository trips, DriverLeaveRepository leaves,
            NotificationService notifications) {
        this.users = users;
        this.trips = trips;
        this.leaves = leaves;
        this.notifications = notifications;
    }

    public List<DriverSchedule> schedules() {
        List<Trip> all = trips.findAll();
        return users.findByRole(Role.DRIVER).stream()
                .map(d -> new DriverSchedule(d.getStaffID(), d.getName(),
                        leaves.findByDriver_StaffID(d.getStaffID()).stream()
                                .map(l -> new Leave(l.getLeaveID(), l.getStartDate(), l.getEndDate())).toList(),
                        all.stream().filter(t -> drives(t, d.getStaffID())).map(this::job).toList()))
                .toList();
    }

    // Records the leave and returns the upcoming trips it affects (FR-036, FR-038)
    public List<Job> markUnavailable(String driverID, Leave input) {
        User driver = users.findByRole(Role.DRIVER).stream().filter(d -> d.getStaffID().equals(driverID))
                .findFirst().orElseThrow(() -> error("Driver not found"));
        DriverLeave leave = new DriverLeave();
        leave.setLeaveID(Ids.next("L"));
        leave.setDriver(driver);
        setDates(leave, input);
        leaves.save(leave);
        return affected(leave, Set.of());
    }

    public List<Job> updateLeave(String leaveID, Leave input) {
        DriverLeave leave = leaves.findById(leaveID).orElseThrow(() -> error("Leave record not found"));
        // trips already affected by the old dates were notified before
        Set<String> notified = new HashSet<>();
        trips.findAll().stream().filter(leave::overlaps).forEach(t -> notified.add(t.getTripID()));
        setDates(leave, input);
        return affected(leave, notified);
    }

    private void setDates(DriverLeave leave, Leave input) {
        if (input.startDate() == null || input.endDate() == null) {
            throw error("Start date and end date are required");
        }
        if (input.endDate().isBefore(input.startDate())) {
            throw error("End date cannot be earlier than start date");
        }
        leave.setStartDate(input.startDate());
        leave.setEndDate(input.endDate());
    }

    private List<Job> affected(DriverLeave leave, Set<String> notified) {
        User driver = leave.getDriver();
        List<Trip> affected = trips.findAll().stream()
                .filter(t -> drives(t, driver.getStaffID()) && leave.overlaps(t)
                        && t.getEndDateTime().isAfter(LocalDateTime.now()))
                .toList();
        for (Trip t : affected) {
            if (notified.contains(t.getTripID())) {
                continue;
            }
            for (User officer : users.findByRole(Role.TRANSPORT_OFFICER)) {
                notifications.send(officer, "Unavailable", "Driver " + driver.getName() + " is unavailable for trip "
                        + t.getTripID() + " (booking " + t.getBooking().getBookingID() + ")");
            }
        }
        return affected.stream().map(this::job).toList();
    }

    private boolean drives(Trip t, String driverID) {
        return t.getTripStatus() != TripStatus.CANCELLED
                && t.getAssignments().stream().anyMatch(a -> a.getDriver().getStaffID().equals(driverID));
    }

    private Job job(Trip t) {
        Booking b = t.getBooking();
        return new Job(t.getTripID(), b.getBookingID(), b.getEventName(),
                b.getPickupLocation() + " → " + b.getDestination(), t.getStartDateTime(), t.getEndDateTime());
    }

    private ResponseStatusException error(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
