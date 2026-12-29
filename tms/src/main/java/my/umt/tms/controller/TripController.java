
package my.umt.tms.controller;

// Import @Valid to validate incoming request data.
import jakarta.validation.Valid;

// Import DTO classes used for receiving trip-related requests and returning trip information.
import my.umt.tms.dto.ActualParticipantsRequest;
import my.umt.tms.dto.TripResponse;

// Import TripService to handle trip-related business logic.
import my.umt.tms.service.TripService;

// Import UserService to retrieve user account information.
import my.umt.tms.service.UserService;

import org.springframework.security.access.prepost.PreAuthorize;

// Import Authentication to retrieve the currently authenticated user's details.
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

// Marks this class as a REST controller that handles HTTP requests
// and returns data directly in the response body.
@RestController

// Defines the base URL for all trip-related endpoints.
// The booking ID is included in the URL to identify the associated booking.
@RequestMapping("/api/bookings/{bookingId}/trip")

// Restricts access to all endpoints in this controller to registered UMT Staff
// only.
@PreAuthorize("hasRole('STAFF')")
public class TripController {

    // Stores the TripService object to handle trip-related operations.
    private final TripService trips;

    // Stores the UserService object to retrieve user account information.
    private final UserService users;

    // Constructor injection to provide the required service dependencies.
    public TripController(TripService trips, UserService users) {
        this.trips = trips;
        this.users = users;
    }

    // Handles GET requests to retrieve trip information associated with a specific
    // booking.
    @GetMapping
    public TripResponse get(@PathVariable String bookingId, Authentication auth) {

        // Retrieves the currently authenticated user's account using their username.
        // Fetches the trip associated with the specified booking that belongs to the
        // current user.
        // Converts the trip information into a TripResponse DTO.
        return TripResponse.from(
                trips.getOwn(bookingId, users.getByUsername(auth.getName())));
    }

    // Handles POST requests to cancel an approved trip.
    @PostMapping("/cancel")
    public TripResponse cancel(@PathVariable String bookingId, Authentication auth) {

        // Retrieves the currently authenticated user's account.
        // Passes the booking ID and user information to the service
        // to process the trip cancellation.
        // Returns the updated trip information as a TripResponse DTO.
        return TripResponse.from(
                trips.cancel(bookingId, users.getByUsername(auth.getName())));
    }

    // Handles PUT requests to submit the actual number of participants
    // attending the scheduled trip.
    @PutMapping("/actual-participants")
    public TripResponse participants(@PathVariable String bookingId,
            @Valid @RequestBody ActualParticipantsRequest request, Authentication auth) {

        // Retrieves the currently authenticated user's account.
        // Validates the submitted participant information and passes
        // the booking ID, user account and actual participant count to the service.
        // Returns the updated trip information as a TripResponse DTO.
        return TripResponse.from(trips.submitActualParticipants(
                bookingId, users.getByUsername(auth.getName()), request.actualParticipants()));
    }
}
