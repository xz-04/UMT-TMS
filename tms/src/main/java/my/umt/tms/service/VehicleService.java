package my.umt.tms.service;

import java.time.LocalDateTime;
import java.util.List;
import my.umt.tms.model.*;
import my.umt.tms.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class VehicleService {
    public record VehicleInput(String plateNo, String description, String type, Integer capacity, String status) {
    }

    public record VehicleView(String plateNo, String description, String type, int capacity, String status,
            boolean onTrip, List<ScheduleService.Job> affected) {
    }

    private final VehicleRepository vehicles;
    private final TripRepository trips;
    private final UserRepository users;
    private final NotificationService notifications;

    public VehicleService(VehicleRepository vehicles, TripRepository trips, UserRepository users,
            NotificationService notifications) {
        this.vehicles = vehicles;
        this.trips = trips;
        this.users = users;
        this.notifications = notifications;
    }

    public List<VehicleView> list() {
        LocalDateTime now = LocalDateTime.now();
        List<Trip> all = trips.findAll();
        return vehicles.findAll().stream().map(v -> new VehicleView(v.getPlateNo(), v.getDescription(),
                v.getVehicleType(), v.getVehicleCapacity(), v.getVehicleStatus(),
                all.stream().anyMatch(t -> uses(t, v.getPlateNo())
                        && !t.getStartDateTime().isAfter(now) && t.getEndDateTime().isAfter(now)),
                v.getVehicleStatus().equals("AVAILABLE") ? List.<ScheduleService.Job>of() : all.stream()
                        .filter(t -> uses(t, v.getPlateNo()) && t.getEndDateTime().isAfter(now))
                        .map(this::job).toList()))
                .toList();
    }

    public void add(VehicleInput in) {
        String plate = in.plateNo() == null ? "" : in.plateNo().replaceAll("\\s", "").toUpperCase();
        if (plate.isEmpty() || plate.length() > 10) {
            throw error("Plate number must be 1 to 10 characters");
        }
        if (vehicles.existsById(plate)) {
            throw error("A vehicle with plate number " + plate + " already exists");
        }
        Vehicle v = new Vehicle();
        v.setPlateNo(plate);
        apply(v, in);
        vehicles.save(v);
    }

    public void update(String plateNo, VehicleInput in) {
        Vehicle v = find(plateNo);
        boolean wasAvailable = v.getVehicleStatus().equals("AVAILABLE");
        apply(v, in);
        if (wasAvailable && !v.getVehicleStatus().equals("AVAILABLE")) {
            // FR-019: tell the officer which upcoming trips are affected
            for (Trip t : trips.findAll()) {
                if (uses(t, plateNo) && t.getEndDateTime().isAfter(LocalDateTime.now())) {
                    for (User officer : users.findByRole(Role.TRANSPORT_OFFICER)) {
                        notifications.send(officer, "Unavailable", "Vehicle " + plateNo + " is unavailable for trip "
                                + t.getTripID() + " (booking " + t.getBooking().getBookingID() + ")");
                    }
                }
            }
        }
    }

    public void delete(String plateNo) {
        Vehicle v = find(plateNo);
        boolean used = trips.findAll().stream()
                .anyMatch(t -> t.getAssignments().stream().anyMatch(a -> a.getVehicle().getPlateNo().equals(plateNo)));
        if (used) {
            throw error("This vehicle has trip records and cannot be deleted. Set it to Under maintenance instead.");
        }
        vehicles.delete(v);
    }

    private void apply(Vehicle v, VehicleInput in) {
        if (in.description() == null || in.description().isBlank() || in.type() == null || in.type().isBlank()) {
            throw error("Description and vehicle type are required");
        }
        if (in.capacity() == null || in.capacity() < 1 || in.capacity() > 99) {
            throw error("Capacity must be from 1 to 99");
        }
        if (!"AVAILABLE".equals(in.status()) && !"UNDER_MAINTENANCE".equals(in.status())
                && !"UNAVAILABLE".equals(in.status())) {
            throw error("Invalid status");
        }
        v.setDescription(in.description().trim());
        v.setVehicleType(in.type());
        v.setVehicleCapacity(in.capacity());
        v.setVehicleStatus(in.status());
    }

    private ScheduleService.Job job(Trip t) {
        Booking b = t.getBooking();
        return new ScheduleService.Job(t.getTripID(), b.getBookingID(), b.getEventName(),
                b.getPickupLocation() + " → " + b.getDestination(), t.getStartDateTime(), t.getEndDateTime());
    }

    private boolean uses(Trip t, String plateNo) {
        return t.getTripStatus() != TripStatus.CANCELLED
                && t.getAssignments().stream().anyMatch(a -> a.getVehicle().getPlateNo().equals(plateNo));
    }

    private Vehicle find(String plateNo) {
        return vehicles.findById(plateNo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
    }

    private ResponseStatusException error(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
