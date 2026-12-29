
package my.umt.tms.dto;

import java.time.LocalDateTime;
import my.umt.tms.model.Trip;
import my.umt.tms.model.TripStatus;

// DTO record for returning trip information to the client.
public record TripResponse(
        String tripID,
        String bookingID,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        Integer actualParticipants,
        TripStatus tripStatus) {

    // Converts a Trip entity into a TripResponse DTO.
    public static TripResponse from(Trip t) {

        return new TripResponse(
                // Retrieves the trip ID and its associated booking ID.
                t.getTripID(),
                t.getBooking().getBookingID(),

                // Retrieves the trip's start and end date/time.
                t.getStartDateTime(),
                t.getEndDateTime(),

                // Retrieves the actual number of participants who attended the trip.
                t.getActualParticipants(),

                // Retrieves the current trip status.
                t.getTripStatus());
    }
}
