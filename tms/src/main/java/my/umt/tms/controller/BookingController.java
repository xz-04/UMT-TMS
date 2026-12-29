
package my.umt.tms.controller;

// Import @Valid to validate incoming request data based on validation annotations.
import jakarta.validation.Valid;

// Import Principal to retrieve the currently authenticated user's identity.
import java.security.Principal;

// Import List to handle collections of booking records.
import java.util.List;

// Import DTO classes used for receiving requests and returning booking information.
import my.umt.tms.dto.*;

// Import the User model to access the current user's account information.
import my.umt.tms.model.User;

// Import service classes to handle booking and user-related business logic.
import my.umt.tms.service.*;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

// Marks this class as a REST controller that handles HTTP requests
// and returns data directly in the response body.
@RestController

// Defines the base URL for all booking-related endpoints.
@RequestMapping("/api/bookings")
public class BookingController {

    // Stores the BookingService object to handle booking-related operations.
    private final BookingService bookingService;

    // Stores the UserService object to retrieve user account information.
    private final UserService userService;

    // Constructor injection to provide the required service dependencies.
    public BookingController(BookingService bookingService, UserService userService) {
        this.bookingService = bookingService;
        this.userService = userService;
    }

    // Retrieves the currently authenticated user's account information
    // using the username obtained from the Principal object.
    private User current(Principal p) {
        return userService.getByUsername(p.getName());
    }

    // Handles POST requests to create a new transport booking.
    @PostMapping

    // Restricts access to registered UMT Staff only.
    @PreAuthorize("hasRole('STAFF')")
    BookingResponse create(Principal p, @Valid @RequestBody BookingRequest request) {

        // Retrieves the current staff account and passes it together with
        // the booking request to the service to create a new booking.
        // Converts the created booking into a BookingResponse DTO.
        return BookingResponse.from(bookingService.create(current(p), request));
    }

    // Handles GET requests to retrieve all bookings submitted by the current staff
    // member.
    @GetMapping

    // Restricts access to registered UMT Staff only.
    @PreAuthorize("hasRole('STAFF')")
    List<BookingResponse> listOwn(Principal p) {

        // Retrieves the current staff member's bookings and converts
        // each booking entity into a BookingResponse DTO.
        return bookingService.listOwn(current(p)).stream()
                .map(BookingResponse::from).toList();
    }

    // Handles GET requests to retrieve a specific booking submitted by the current
    // staff member.
    @GetMapping("/{id}")

    // Restricts access to registered UMT Staff only.
    @PreAuthorize("hasRole('STAFF')")
    BookingResponse getOwn(Principal p, @PathVariable String id) {

        // Retrieves the specified booking belonging to the current staff member
        // and converts it into a BookingResponse DTO.
        return BookingResponse.from(bookingService.getOwn(current(p), id));
    }

    // Handles GET requests to retrieve bookings awaiting PTj approval.
    @GetMapping("/pending")

    // Restricts access to PTj users only.
    @PreAuthorize("hasRole('PTJ')")
    List<BookingResponse> pending(Principal p) {

        // Retrieves bookings pending PTj review based on the current PTj user's
        // account.
        // Converts each booking into a BookingResponse DTO.
        return bookingService.pendingForPtj(current(p)).stream()
                .map(BookingResponse::from).toList();
    }

    // Handles GET requests to retrieve bookings belonging to the PTj user's
    // department.
    @GetMapping("/department")

    // Restricts access to PTj users only.
    @PreAuthorize("hasRole('PTJ')")
    List<BookingResponse> department(Principal p) {

        // Retrieves bookings associated with the current PTj user's department
        // and converts each booking into a BookingResponse DTO.
        return bookingService.forDepartment(current(p)).stream()
                .map(BookingResponse::from).toList();
    }

    // Handles POST requests to review a booking at the PTj approval stage.
    @PostMapping("/{id}/ptj-review")

    // Restricts access to PTj users only.
    @PreAuthorize("hasRole('PTJ')")
    BookingResponse ptjReview(Principal p, @PathVariable String id,
            @Valid @RequestBody ReviewRequest request) {

        // Retrieves the current PTj user's account and submits the booking review
        // details to the service for approval or rejection processing.
        // Converts the updated booking into a BookingResponse DTO.
        return BookingResponse.from(bookingService.ptjReview(current(p), id, request));
    }

    // Handles GET requests to retrieve bookings that have been approved by PTj
    // and are awaiting Transport Officer review.
    @GetMapping("/ptj-approved")

    // Restricts access to Transport Officers only.
    @PreAuthorize("hasRole('TRANSPORT_OFFICER')")
    List<BookingResponse> ptjApproved() {

        // Retrieves bookings awaiting Transport Officer review
        // and converts each booking into a BookingResponse DTO.
        return bookingService.pendingForOfficer().stream()
                .map(BookingResponse::from).toList();
    }

    // Handles POST requests to review a booking at the Transport Officer approval
    // stage.
    @PostMapping("/{id}/officer-review")

    // Restricts access to Transport Officers only.
    @PreAuthorize("hasRole('TRANSPORT_OFFICER')")
    BookingResponse officerReview(Principal p, @PathVariable String id,
            @Valid @RequestBody ReviewRequest request) {

        // Retrieves the current Transport Officer's account and submits
        // the booking review details to the service for processing.
        // Converts the updated booking into a BookingResponse DTO.
        return BookingResponse.from(bookingService.officerReview(current(p), id, request));
    }
}
