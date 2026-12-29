package my.umt.tms.controller;

import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import my.umt.tms.dto.*;
import my.umt.tms.model.User;
import my.umt.tms.service.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService bookingService;
    private final UserService userService;

    public BookingController(BookingService bookingService, UserService userService) {
        this.bookingService = bookingService;
        this.userService = userService;
    }

    private User current(Principal p) {
        return userService.getByUsername(p.getName());
    }

    @PostMapping
    @PreAuthorize("hasRole('STAFF')")
    BookingResponse create(Principal p, @Valid @RequestBody BookingRequest request) {
        return BookingResponse.from(bookingService.create(current(p), request));
    }

    @GetMapping
    @PreAuthorize("hasRole('STAFF')")
    List<BookingResponse> listOwn(Principal p) {
        return bookingService.listOwn(current(p)).stream().map(BookingResponse::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('STAFF')")
    BookingResponse getOwn(Principal p, @PathVariable String id) {
        return BookingResponse.from(bookingService.getOwn(current(p), id));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('PTJ')")
    List<BookingResponse> pending(Principal p) {
        return bookingService.pendingForPtj(current(p)).stream().map(BookingResponse::from).toList();
    }

    @GetMapping("/department")
    @PreAuthorize("hasRole('PTJ')")
    List<BookingResponse> department(Principal p) {
        return bookingService.forDepartment(current(p)).stream().map(BookingResponse::from).toList();
    }

    @PostMapping("/{id}/ptj-review")
    @PreAuthorize("hasRole('PTJ')")
    BookingResponse ptjReview(Principal p, @PathVariable String id, @Valid @RequestBody ReviewRequest request) {
        return BookingResponse.from(bookingService.ptjReview(current(p), id, request));
    }

    @GetMapping("/ptj-approved")
    @PreAuthorize("hasRole('TRANSPORT_OFFICER')")
    List<BookingResponse> ptjApproved() {
        return bookingService.pendingForOfficer().stream().map(BookingResponse::from).toList();
    }

    @PostMapping("/{id}/officer-review")
    @PreAuthorize("hasRole('TRANSPORT_OFFICER')")
    BookingResponse officerReview(Principal p, @PathVariable String id, @Valid @RequestBody ReviewRequest request) {
        return BookingResponse.from(bookingService.officerReview(current(p), id, request));
    }
}