
package my.umt.tms.controller;

// Import List to handle a collection of vehicle and driver assignment pairs.
import java.util.List;

// Import the AssignmentService to handle assignment-related business logic.
import my.umt.tms.service.AssignmentService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

// Marks this class as a REST controller that handles HTTP requests
// and returns data directly in the response body.
@RestController

// Defines the base URL for all endpoints in this controller.
@RequestMapping("/api/assignments")

// Restricts access to all endpoints in this controller to Transport Officers
// only.
@PreAuthorize("hasRole('TRANSPORT_OFFICER')")
public class AssignmentController {

    // Stores the AssignmentService object to handle assignment operations.
    private final AssignmentService assignments;

    // Constructor injection to provide the AssignmentService dependency.
    public AssignmentController(AssignmentService assignments) {
        this.assignments = assignments;
    }

    // Defines a request record to receive a list of vehicle and driver assignment
    // pairs.
    record AssignRequest(List<AssignmentService.Pair> pairs) {
    }

    // Handles GET requests to retrieve available assignment resources for a
    // specific trip.
    // The trip ID is obtained from the URL path.
    @GetMapping("/{tripID}")
    AssignmentService.Resources resources(@PathVariable("tripID") String tripID) {

        // Calls the service to retrieve the available assignment resources for the
        // trip.
        return assignments.resources(tripID);
    }

    // Handles PUT requests to assign vehicles and drivers to a specific trip.
    @PutMapping("/{tripID}")
    void assign(@PathVariable("tripID") String tripID, @RequestBody AssignRequest request) {

        // Passes the trip ID and assignment pairs to the service for processing.
        assignments.assign(tripID, request.pairs());
    }
}
