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

// Marks this class as a Spring service component.
// All public methods run within database transactions by default.
@Service
@Transactional
public class AssignmentService {

    // Record representing a vehicle and driver pair selected for a trip.
    public record Pair(String plateNo, String driverID) {
    }

    // Record containing information about an available or unavailable resource.
    // Used to provide resource details and availability reasons to the application.
    public record Resource(String id, String label, int capacity, boolean available, String reason) {
    }

    // Record containing the available resources and current assignments for a trip.
    public record Resources(List<Resource> vehicles, List<Resource> drivers, List<Pair> current) {
    }

    // Repositories and service required for retrieving trips, vehicles, users,
    // driver records and sending assignment notifications.
    private final TripRepository trips;
    private final VehicleRepository vehicles;
    private final UserRepository users;
    private final DriverLockRepository driverLocks;
    private final NotificationService notifications;

    // Repository for retrieving driver leave records.
    private final DriverLeaveRepository leaves;

    // Constructor injection for the required repositories and notification service.
    public AssignmentService(TripRepository trips, VehicleRepository vehicles, UserRepository users,
            DriverLockRepository driverLocks, NotificationService notifications, DriverLeaveRepository leaves) {
        this.leaves = leaves;
        this.trips = trips;
        this.vehicles = vehicles;
        this.users = users;
        this.driverLocks = driverLocks;
        this.notifications = notifications;
    }

    // Retrieves vehicles, drivers and their availability for a specific trip.
    public Resources resources(String tripID) {

        // Finds the requested trip or returns a NOT_FOUND error.
        Trip trip = find(tripID);

        // Retrieves other trips that overlap with the requested trip's schedule.
        List<Trip> clashes = overlapping(trip);

        // Retrieves all vehicles and determines their availability.
        List<Resource> vehicleList = vehicles.findAll().stream().map(v -> {

            // Checks whether the vehicle is under maintenance or has another
            // unavailable status. If its status is AVAILABLE, checks for
            // overlapping trip assignments.
            String reason = !v.getVehicleStatus().equals("AVAILABLE")
                    ? (v.getVehicleStatus().equals("UNDER_MAINTENANCE") ? "Under maintenance" : "Unavailable")
                    : vehicleClash(clashes, v.getPlateNo());

            // Creates a resource object containing the vehicle's information
            // and availability status.
            return new Resource(v.getPlateNo(), v.getPlateNo() + " · " + v.getVehicleType(),
                    v.getVehicleCapacity(), reason == null, reason);
        }).toList();

        // Retrieves all users with the DRIVER role and checks their availability.
        List<Resource> driverList = users.findByRole(Role.DRIVER).stream().map(d -> {

            // Checks whether the driver is on leave or assigned to another
            // overlapping trip.
            String reason = onLeave(d.getStaffID(), trip) ? "On leave" : driverClash(clashes, d.getStaffID());

            // Creates a resource object containing the driver's information
            // and availability status.
            return new Resource(d.getStaffID(), d.getName() + " · " + d.getStaffID(), 0, reason == null, reason);
        }).toList();

        // Retrieves the vehicle and driver pairs currently assigned to the trip.
        List<Pair> current = trip.getAssignments().stream()
                .map(a -> new Pair(a.getVehicle().getPlateNo(), a.getDriver().getStaffID())).toList();

        // Returns the vehicle list, driver list and current assignments.
        return new Resources(vehicleList, driverList, current);
    }

    // Assigns vehicles and drivers to a trip.
    // READ_COMMITTED ensures the transaction reads only committed database changes.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void assign(String tripID, List<Pair> pairs) {

        // Retrieves the trip that requires vehicle and driver assignments.
        Trip trip = find(tripID);

        // Allows assignment only when the trip is awaiting assignment
        // or has already been assigned and requires reallocation.
        if (trip.getTripStatus() != TripStatus.AWAITING_ASSIGNMENT && trip.getTripStatus() != TripStatus.ASSIGNED) {
            throw error("This trip can no longer be assigned");
        }

        // Prevents assignment if the trip has already started.
        if (!trip.getStartDateTime().isAfter(LocalDateTime.now())) {
            throw error("The trip has already started");
        }

        // Ensures that at least one vehicle and driver pair is selected.
        if (pairs == null || pairs.isEmpty()) {
            throw error("Select at least one vehicle and driver");
        }

        // Prevents the same vehicle or driver from being selected more than once.
        if (pairs.stream().map(Pair::plateNo).distinct().count() != pairs.size()
                || pairs.stream().map(Pair::driverID).distinct().count() != pairs.size()) {
            throw error("A vehicle or driver was selected twice");
        }

        // Stores the new trip assignments before updating the existing assignments.
        List<TripAssignment> chosen = new ArrayList<>();

        // Tracks the total seating capacity of the selected vehicles.
        int seats = 0;

        // Locks resources in a consistent vehicle plate number order
        // to help reduce the possibility of database deadlocks.
        // Availability is checked again after obtaining the locks.
        for (Pair p : pairs.stream().sorted(Comparator.comparing(Pair::plateNo)).toList()) {

            // Retrieves and locks the selected vehicle record.
            // Returns an error if the vehicle does not exist.
            Vehicle vehicle = vehicles.findForUpdate(p.plateNo()).orElseThrow(() -> error("Vehicle not found"));

            // Retrieves and locks the selected driver record.
            // Ensures that the selected user has the DRIVER role.
            User driver = driverLocks.findForUpdate(p.driverID()).filter(d -> d.getRole() == Role.DRIVER)
                    .orElseThrow(() -> error("Driver not found"));

            // Retrieves overlapping trips again after locking the selected resources.
            // This helps verify availability using the latest committed records.
            List<Trip> clashes = overlapping(trip);

            // Checks whether the vehicle is marked as AVAILABLE
            // and is not assigned to another overlapping trip.
            if (!vehicle.getVehicleStatus().equals("AVAILABLE") || vehicleClash(clashes, p.plateNo()) != null) {
                throw error(p.plateNo() + " is not available");
            }

            // Checks whether the driver is on leave or assigned to another
            // overlapping trip.
            if (onLeave(p.driverID(), trip) || driverClash(clashes, p.driverID()) != null) {
                throw error(driver.getName() + " is not available");
            }

            // Creates a new trip assignment record.
            TripAssignment a = new TripAssignment();

            // Generates a unique assignment ID.
            a.setAssignmentID(Ids.next("A"));

            // Links the assignment to the selected trip, vehicle and driver.
            a.setTrip(trip);
            a.setVehicle(vehicle);
            a.setDriver(driver);

            // Adds the validated assignment to the temporary list.
            chosen.add(a);

            // Adds the vehicle's seating capacity to the total capacity.
            seats += vehicle.getVehicleCapacity();
        }

        // Retrieves the booking associated with the trip.
        Booking booking = trip.getBooking();

        // Uses the actual participant count if available.
        // Otherwise, uses the expected participant count from the booking.
        int people = trip.getActualParticipants() != null ? trip.getActualParticipants()
                : booking.getExpectedParticipants();

        // Ensures that the selected vehicles provide enough seats
        // for all participants.
        if (seats < people) {
            throw error("Only " + seats + " seats selected for " + people + " participants");
        }

        // Determines whether this operation is a new assignment
        // or a reallocation of existing vehicles and drivers.
        boolean adjusting = !trip.getAssignments().isEmpty();

        // Stores the drivers from both the existing and new assignments.
        // LinkedHashMap prevents duplicate driver notifications while
        // maintaining insertion order.
        Map<String, User> drivers = new LinkedHashMap<>();

        // Adds drivers from the existing assignments to the notification list.
        trip.getAssignments().forEach(a -> drivers.put(a.getDriver().getStaffID(), a.getDriver()));

        // Adds drivers from the newly selected assignments.
        trip.getAssignments().clear();
        chosen.forEach(a -> drivers.put(a.getDriver().getStaffID(), a.getDriver()));

        // Replaces the existing assignments with the newly selected assignments.
        trip.getAssignments().addAll(chosen);

        // Updates the trip status to ASSIGNED.
        trip.setTripStatus(TripStatus.ASSIGNED);

        // Creates a message describing the trip and its associated booking.
        String about = "trip " + trip.getTripID() + " (booking " + booking.getBookingID() + ") on "
                + trip.getStartDateTime().toLocalDate();

        // Notifies the booking applicant about the new assignment or reallocation.
        notifications.send(booking.getStaff(), adjusting ? "Reallocation" : "Assignment",
                (adjusting ? "Vehicle or driver changed for " : "Vehicle and driver assigned to ") + about);

        // Notifies all drivers involved in the previous or new assignments
        // that their schedules have been updated.
        drivers.values().forEach(d -> notifications.send(d, "Assignment", "Your schedule was updated for " + about));
    }

    // Checks whether a driver has any leave record that overlaps with the trip.
    private boolean onLeave(String driverID, Trip trip) {
        return leaves.findByDriver_StaffID(driverID).stream().anyMatch(l -> l.overlaps(trip));
    }

    // Retrieves a trip using its ID.
    // Throws a NOT_FOUND error if the trip does not exist.
    private Trip find(String tripID) {
        return trips.findById(tripID)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
    }

    // Retrieves trips that overlap with the specified trip's date and time.
    // Excludes the current trip and trips with CANCELLED status.
    private List<Trip> overlapping(Trip trip) {
        return trips.findAll().stream()
                .filter(t -> !t.getTripID().equals(trip.getTripID()) && t.getTripStatus() != TripStatus.CANCELLED)
                .filter(t -> t.getStartDateTime().isBefore(trip.getEndDateTime())
                        && t.getEndDateTime().isAfter(trip.getStartDateTime()))
                .toList();
    }

    // Checks whether a vehicle is already assigned to another overlapping trip.
    // Returns a message containing the conflicting trip ID if a clash is found.
    private String vehicleClash(List<Trip> clashes, String plateNo) {
        return clashes.stream()
                .filter(t -> t.getAssignments().stream().anyMatch(a -> a.getVehicle().getPlateNo().equals(plateNo)))
                .map(t -> "Already assigned to " + t.getTripID()).findFirst().orElse(null);
    }

    // Checks whether a driver is already assigned to another overlapping trip.
    // Returns a message containing the conflicting trip ID if a clash is found.
    private String driverClash(List<Trip> clashes, String driverID) {
        return clashes.stream()
                .filter(t -> t.getAssignments().stream().anyMatch(a -> a.getDriver().getStaffID().equals(driverID)))
                .map(t -> "Already assigned to " + t.getTripID()).findFirst().orElse(null);
    }

    // Creates a BAD_REQUEST exception with the specified error message.
    // Used when an assignment fails validation or availability checks.
    private ResponseStatusException error(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
