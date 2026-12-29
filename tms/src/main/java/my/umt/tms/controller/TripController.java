package my.umt.tms.controller;

import jakarta.validation.Valid;
import my.umt.tms.dto.ActualParticipantsRequest;
import my.umt.tms.dto.TripResponse;
import my.umt.tms.service.TripService;
import my.umt.tms.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings/{bookingId}/trip")
@PreAuthorize("hasRole('STAFF')")
public class TripController {
    private final TripService trips;
    private final UserService users;

    public TripController(TripService trips, UserService users) {
        this.trips = trips;
        this.users = users;
    }

    @GetMapping
    public TripResponse get(@PathVariable String bookingId, Authentication auth) {
        return TripResponse.from(trips.getOwn(bookingId, users.getByUsername(auth.getName())));
    }

    @PostMapping("/cancel")
    public TripResponse cancel(@PathVariable String bookingId, Authentication auth) {
        return TripResponse.from(trips.cancel(bookingId, users.getByUsername(auth.getName())));
    }

    @PutMapping("/actual-participants")
    public TripResponse participants(@PathVariable String bookingId,
            @Valid @RequestBody ActualParticipantsRequest request, Authentication auth) {
        return TripResponse.from(trips.submitActualParticipants(
                bookingId, users.getByUsername(auth.getName()), request.actualParticipants()));
    }
}