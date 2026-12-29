package my.umt.tms.service;

import java.time.LocalDateTime;
import java.util.*;
import my.umt.tms.model.*;
import my.umt.tms.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class AssignmentService {
    public record Pair(String plateNo, String driverID) {
    }

    public record Resource(String id, String label, int capacity, boolean available, String reason) {
    }

    public record Resources(List<Resource> vehicles, List<Resource> drivers, List<Pair> current) {
    }

    private final TripRepository trips;
    private final VehicleRepository vehicles;
    private final UserRepository users;
    private final DriverLockRepository driverLocks;
    private final NotificationService notifications;

    private final DriverLeaveRepository leaves;

    public AssignmentService(TripRepository trips, VehicleRepository vehicles, UserRepository users,
            DriverLockRepository driverLocks, NotificationService notifications, DriverLeaveRepository leaves) {
        this.leaves = leaves;
        this.trips = trips;
        this.vehicles = vehicles;
        this.users = users;
        this.driverLocks = driverLocks;
        this.notifications = notifications;
    }

    public Resources resources(String tripID) {
        Trip trip = find(tripID);
        List<Trip> clashes = overlapping(trip);
        List<Resource> vehicleList = vehicles.findAll().stream().map(v -> {
            String reason = !v.getVehicleStatus().equals("AVAILABLE") ? (v.getVehicleStatus().equals("UNDER_MAINTENANCE") ? "Under maintenance" : "Unavailable")
                    : vehicleClash(clashes, v.getPlateNo());
            return new Resource(v.getPlateNo(), v.getPlateNo() + " · " + v.getVehicleType(),
                    v.getVehicleCapacity(), reason == null, reason);
        }).toList();
        List<Resource> driverList = users.findByRole(Role.DRIVER).stream().map(d -> {
            String reason = onLeave(d.getStaffID(), trip) ? "On leave" : driverClash(clashes, d.getStaffID());
            return new Resource(d.getStaffID(), d.getName() + " · " + d.getStaffID(), 0, reason == null, reason);
        }).toList();
        List<Pair> current = trip.getAssignments().stream()
                .map(a -> new Pair(a.getVehicle().getPlateNo(), a.getDriver().getStaffID())).toList();
        return new Resources(vehicleList, driverList, current);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void assign(String tripID, List<Pair> pairs) {
        Trip trip = find(tripID);
        if (trip.getTripStatus() != TripStatus.AWAITING_ASSIGNMENT && trip.getTripStatus() != TripStatus.ASSIGNED) {
            throw error("This trip can no longer be assigned");
        }
        if (!trip.getStartDateTime().isAfter(LocalDateTime.now())) {
            throw error("The trip has already started");
        }
        if (pairs == null || pairs.isEmpty()) {
            throw error("Select at least one vehicle and driver");
        }
        if (pairs.stream().map(Pair::plateNo).distinct().count() != pairs.size()
                || pairs.stream().map(Pair::driverID).distinct().count() != pairs.size()) {
            throw error("A vehicle or driver was selected twice");
        }
        List<TripAssignment> chosen = new ArrayList<>();
        int seats = 0;
        // Lock in a fixed order to avoid deadlocks, then check for clashes
        for (Pair p : pairs.stream().sorted(Comparator.comparing(Pair::plateNo)).toList()) {
            Vehicle vehicle = vehicles.findForUpdate(p.plateNo()).orElseThrow(() -> error("Vehicle not found"));
            User driver = driverLocks.findForUpdate(p.driverID()).filter(d -> d.getRole() == Role.DRIVER)
                    .orElseThrow(() -> error("Driver not found"));
            List<Trip> clashes = overlapping(trip);
            if (!vehicle.getVehicleStatus().equals("AVAILABLE") || vehicleClash(clashes, p.plateNo()) != null) {
                throw error(p.plateNo() + " is not available");
            }
            if (onLeave(p.driverID(), trip) || driverClash(clashes, p.driverID()) != null) {
                throw error(driver.getName() + " is not available");
            }
            TripAssignment a = new TripAssignment();
            a.setAssignmentID(Ids.next("A"));
            a.setTrip(trip);
            a.setVehicle(vehicle);
            a.setDriver(driver);
            chosen.add(a);
            seats += vehicle.getVehicleCapacity();
        }
        Booking booking = trip.getBooking();
        int people = trip.getActualParticipants() != null ? trip.getActualParticipants()
                : booking.getExpectedParticipants();
        if (seats < people) {
            throw error("Only " + seats + " seats selected for " + people + " participants");
        }

        boolean adjusting = !trip.getAssignments().isEmpty();
        Map<String, User> drivers = new LinkedHashMap<>();
        trip.getAssignments().forEach(a -> drivers.put(a.getDriver().getStaffID(), a.getDriver()));
        chosen.forEach(a -> drivers.put(a.getDriver().getStaffID(), a.getDriver()));

        trip.getAssignments().clear();
        trip.getAssignments().addAll(chosen);
        trip.setTripStatus(TripStatus.ASSIGNED);

        String about = "trip " + trip.getTripID() + " (booking " + booking.getBookingID() + ") on "
                + trip.getStartDateTime().toLocalDate();
        notifications.send(booking.getStaff(), adjusting ? "Reallocation" : "Assignment",
                (adjusting ? "Vehicle or driver changed for " : "Vehicle and driver assigned to ") + about);
        drivers.values().forEach(d -> notifications.send(d, "Assignment", "Your schedule was updated for " + about));
    }

    private boolean onLeave(String driverID, Trip trip) {
        return leaves.findByDriver_StaffID(driverID).stream().anyMatch(l -> l.overlaps(trip));
    }

    private Trip find(String tripID) {
        return trips.findById(tripID)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
    }

    private List<Trip> overlapping(Trip trip) {
        return trips.findAll().stream()
                .filter(t -> !t.getTripID().equals(trip.getTripID()) && t.getTripStatus() != TripStatus.CANCELLED)
                .filter(t -> t.getStartDateTime().isBefore(trip.getEndDateTime())
                        && t.getEndDateTime().isAfter(trip.getStartDateTime()))
                .toList();
    }

    private String vehicleClash(List<Trip> clashes, String plateNo) {
        return clashes.stream()
                .filter(t -> t.getAssignments().stream().anyMatch(a -> a.getVehicle().getPlateNo().equals(plateNo)))
                .map(t -> "Already assigned to " + t.getTripID()).findFirst().orElse(null);
    }

    private String driverClash(List<Trip> clashes, String driverID) {
        return clashes.stream()
                .filter(t -> t.getAssignments().stream().anyMatch(a -> a.getDriver().getStaffID().equals(driverID)))
                .map(t -> "Already assigned to " + t.getTripID()).findFirst().orElse(null);
    }

    private ResponseStatusException error(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
