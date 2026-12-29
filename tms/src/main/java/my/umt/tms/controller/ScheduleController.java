
package my.umt.tms.controller;

// Import List to handle collections of driver schedules and affected trips.
import java.util.List;

// Import ScheduleService to handle driver schedule and availability-related operations.
import my.umt.tms.service.ScheduleService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

// Marks this class as a REST controller that handles HTTP requests
// and returns data directly in the response body.
@RestController

// Defines the base URL for all driver schedule-related endpoints.
@RequestMapping("/api/drivers")

// Restricts access to all endpoints in this controller to Transport Officers
// only.
@PreAuthorize("hasRole('TRANSPORT_OFFICER')")
public class ScheduleController {

    // Stores the ScheduleService object to handle driver schedule operations.
    private final ScheduleService schedules;

    // Constructor injection to provide the ScheduleService dependency.
    public ScheduleController(ScheduleService schedules) {
        this.schedules = schedules;
    }

    // Handles GET requests to retrieve the schedules of all drivers.
    @GetMapping
    List<ScheduleService.DriverSchedule> list() {

        // Calls the service to retrieve and return the driver schedule information.
        return schedules.schedules();
    }

    // Handles PUT requests to update an existing driver's leave record.
    @PutMapping("/leave/{leaveID}")
    List<ScheduleService.Job> updateLeave(@PathVariable("leaveID") String leaveID,
            @RequestBody ScheduleService.Leave leave) {

        // Retrieves the leave ID from the URL and passes it together with
        // the updated leave information to the service for processing.
        // Returns the list of affected trips after the leave record is updated.
        return schedules.updateLeave(leaveID, leave);
    }

    // Handles POST requests to record a new leave or unavailability period for a
    // driver.
    @PostMapping("/{driverID}/leave")
    List<ScheduleService.Job> leave(@PathVariable("driverID") String driverID,
            @RequestBody ScheduleService.Leave leave) {

        // Retrieves the driver ID from the URL and passes it together with
        // the leave details to the service to mark the driver as unavailable.
        // Returns the list of trips affected by the driver's unavailability.
        return schedules.markUnavailable(driverID, leave);
    }
}
