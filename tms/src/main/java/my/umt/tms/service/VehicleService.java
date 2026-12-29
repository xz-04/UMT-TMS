package my.umt.tms.service;

import java.time.LocalDateTime;
import java.util.List;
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
public class VehicleService {

    // Represents the information required when adding or updating a vehicle.
    public record VehicleInput(
            String plateNo,
            String description,
            String type,
            Integer capacity,
            String status) {
    }

    // Represents the vehicle information displayed in the system,
    // including its current trip status and affected upcoming trips.
    public record VehicleView(
            String plateNo,
            String description,
            String type,
            int capacity,
            String status,
            boolean onTrip,
            List<ScheduleService.Job> affected) {
    }

    // Repository used to save, update, retrieve and delete vehicle records.
    private final VehicleRepository vehicles;

    // Repository used to retrieve trip records.
    private final TripRepository trips;

    // Repository used to retrieve users based on their roles.
    private final UserRepository users;

    // Service used to send notifications to Transport Officers.
    private final NotificationService notifications;

    // Constructor injection for the required repositories and notification service.
    public VehicleService(
            VehicleRepository vehicles,
            TripRepository trips,
            UserRepository users,
            NotificationService notifications) {
        this.vehicles = vehicles;
        this.trips = trips;
        this.users = users;
        this.notifications = notifications;
    }

    // Retrieves all vehicles and prepares their information for display.
    public List<VehicleView> list() {

        // Gets the current date and time.
        LocalDateTime now = LocalDateTime.now();

        // Retrieves all trip records from the database.
        List<Trip> all = trips.findAll();

        // Retrieves all vehicles and converts each vehicle into a VehicleView object.
        return vehicles.findAll().stream()
                .map(v -> new VehicleView(
                        v.getPlateNo(),
                        v.getDescription(),
                        v.getVehicleType(),
                        v.getVehicleCapacity(),
                        v.getVehicleStatus(),

                        // Checks whether the vehicle is currently being used
                        // by a non-cancelled trip that has started but not yet ended.
                        all.stream().anyMatch(t -> uses(t, v.getPlateNo())
                                && !t.getStartDateTime().isAfter(now)
                                && t.getEndDateTime().isAfter(now)),

                        // If the vehicle status is AVAILABLE, returns an empty list.
                        // Otherwise, retrieves upcoming trips assigned to the vehicle
                        // and converts them into Job objects.
                        v.getVehicleStatus().equals("AVAILABLE")
                                ? List.<ScheduleService.Job>of()
                                : all.stream()
                                        .filter(t -> uses(t, v.getPlateNo())
                                                && t.getEndDateTime().isAfter(now))
                                        .map(this::job)
                                        .toList()))
                .toList();
    }

    // Registers a new vehicle in the system.
    public void add(VehicleInput in) {

        // Removes whitespace from the plate number and converts it to uppercase.
        // Uses an empty string if the supplied plate number is null.
        String plate = in.plateNo() == null
                ? ""
                : in.plateNo().replaceAll("\\s", "").toUpperCase();

        // Validates that the plate number contains between 1 and 10 characters.
        if (plate.isEmpty() || plate.length() > 10) {
            throw error("Plate number must be 1 to 10 characters");
        }

        // Checks whether a vehicle with the same plate number already exists.
        if (vehicles.existsById(plate)) {
            throw error("A vehicle with plate number " + plate + " already exists");
        }

        // Creates a new Vehicle object.
        Vehicle v = new Vehicle();

        // Assigns the cleaned and formatted plate number.
        v.setPlateNo(plate);

        // Validates and assigns the remaining vehicle information.
        apply(v, in);

        // Saves the new vehicle record in the database.
        vehicles.save(v);
    }

    // Updates the information and status of an existing vehicle.
    public void update(String plateNo, VehicleInput in) {

        // Retrieves the vehicle using its plate number.
        Vehicle v = find(plateNo);

        // Checks whether the vehicle was previously marked as AVAILABLE.
        boolean wasAvailable = v.getVehicleStatus().equals("AVAILABLE");

        // Validates and applies the updated vehicle information.
        apply(v, in);

        // Checks whether the vehicle has changed from AVAILABLE
        // to another status, such as UNDER_MAINTENANCE or UNAVAILABLE.
        if (wasAvailable && !v.getVehicleStatus().equals("AVAILABLE")) {

            // FR-019: Identifies upcoming trips affected by the vehicle's unavailability.
            for (Trip t : trips.findAll()) {

                // Checks whether the trip uses this vehicle
                // and has not yet ended.
                if (uses(t, plateNo)
                        && t.getEndDateTime().isAfter(LocalDateTime.now())) {

                    // Sends an unavailability notification to every Transport Officer.
                    for (User officer : users.findByRole(Role.TRANSPORT_OFFICER)) {
                        notifications.send(
                                officer,
                                "Unavailable",
                                "Vehicle " + plateNo + " is unavailable for trip "
                                        + t.getTripID() + " (booking " + t.getBooking().getBookingID() + ")");
                    }
                }
            }
        }
    }

    // Deletes an existing vehicle if it has never been assigned to a trip.
    public void delete(String plateNo) {

        // Retrieves the vehicle using its plate number.
        Vehicle v = find(plateNo);

        // Checks whether the vehicle has been used in any trip assignment.
        // Cancelled trips are also included in this deletion check.
        boolean used = trips.findAll().stream()
                .anyMatch(t -> t.getAssignments().stream()
                        .anyMatch(a -> a.getVehicle().getPlateNo().equals(plateNo)));

        // Prevents deletion if the vehicle has existing trip assignment records.
        if (used) {
            throw error("This vehicle has trip records and cannot be deleted. Set it to Under maintenance instead.");
        }

        // Deletes the vehicle record from the database.
        vehicles.delete(v);
    }

    // Validates and applies the vehicle information.
    // This method is shared by the add() and update() methods.
    private void apply(Vehicle v, VehicleInput in) {

        // Ensures that the vehicle description and type are provided.
        if (in.description() == null || in.description().isBlank()
                || in.type() == null || in.type().isBlank()) {
            throw error("Description and vehicle type are required");
        }

        // Ensures that the vehicle capacity is between 1 and 99.
        if (in.capacity() == null || in.capacity() < 1 || in.capacity() > 99) {
            throw error("Capacity must be from 1 to 99");
        }

        // Allows only the supported vehicle statuses.
        if (!"AVAILABLE".equals(in.status())
                && !"UNDER_MAINTENANCE".equals(in.status())
                && !"UNAVAILABLE".equals(in.status())) {
            throw error("Invalid status");
        }

        // Assigns the validated vehicle description after removing
        // unnecessary whitespace at the beginning and end.
        v.setDescription(in.description().trim());

        // Assigns the vehicle type.
        v.setVehicleType(in.type());

        // Assigns the vehicle seating capacity.
        v.setVehicleCapacity(in.capacity());

        // Updates the vehicle status.
        v.setVehicleStatus(in.status());
    }

    // Converts a Trip entity into a Job object for displaying
    // trip information in the vehicle schedule.
    private ScheduleService.Job job(Trip t) {

        // Retrieves the booking associated with the trip.
        Booking b = t.getBooking();

        // Creates a Job object containing the trip and booking details.
        return new ScheduleService.Job(
                t.getTripID(),
                b.getBookingID(),
                b.getEventName(),
                b.getPickupLocation() + " → " + b.getDestination(),
                t.getStartDateTime(),
                t.getEndDateTime());
    }

    // Checks whether a trip uses the specified vehicle.
    private boolean uses(Trip t, String plateNo) {

        // Excludes cancelled trips and checks whether the vehicle
        // is included in the trip's assignments.
        return t.getTripStatus() != TripStatus.CANCELLED
                && t.getAssignments().stream()
                        .anyMatch(a -> a.getVehicle().getPlateNo().equals(plateNo));
    }

    // Retrieves a vehicle using its plate number.
    private Vehicle find(String plateNo) {

        // Returns the vehicle if found.
        // Otherwise, throws a 404 NOT_FOUND exception.
        return vehicles.findById(plateNo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Vehicle not found"));
    }

    // Creates a BAD_REQUEST exception with the specified error message.
    private ResponseStatusException error(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
