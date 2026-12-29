
package my.umt.tms.controller;

// Import List to handle a collection of vehicle records.
import java.util.List;

// Import VehicleService to handle vehicle-related business logic.
import my.umt.tms.service.VehicleService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

// Marks this class as a REST controller that handles HTTP requests
// and returns data directly in the response body.
@RestController

// Defines the base URL for all vehicle-related endpoints.
@RequestMapping("/api/vehicles")

// Restricts access to all endpoints in this controller to Transport Officers
// only.
@PreAuthorize("hasRole('TRANSPORT_OFFICER')")
public class VehicleController {

    // Stores the VehicleService object to handle vehicle management operations.
    private final VehicleService vehicles;

    // Constructor injection to provide the VehicleService dependency.
    public VehicleController(VehicleService vehicles) {
        this.vehicles = vehicles;
    }

    // Handles GET requests to retrieve all vehicle records.
    @GetMapping
    List<VehicleService.VehicleView> list() {

        // Calls the service to retrieve and return the list of vehicles.
        return vehicles.list();
    }

    // Handles POST requests to register a new vehicle.
    @PostMapping
    void add(@RequestBody VehicleService.VehicleInput input) {

        // Passes the submitted vehicle information to the service
        // to create and save a new vehicle record.
        vehicles.add(input);
    }

    // Handles PUT requests to update an existing vehicle record.
    @PutMapping("/{plateNo}")
    void update(@PathVariable("plateNo") String plateNo,
            @RequestBody VehicleService.VehicleInput input) {

        // Retrieves the vehicle registration number from the URL
        // and passes it together with the updated vehicle information
        // to the service for processing.
        vehicles.update(plateNo, input);
    }

    // Handles DELETE requests to remove an existing vehicle record.
    @DeleteMapping("/{plateNo}")
    void delete(@PathVariable("plateNo") String plateNo) {

        // Retrieves the vehicle registration number from the URL
        // and passes it to the service to delete the corresponding vehicle record.
        vehicles.delete(plateNo);
    }
}
