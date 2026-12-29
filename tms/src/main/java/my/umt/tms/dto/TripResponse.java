package my.umt.tms.dto;

import java.time.LocalDateTime;
import my.umt.tms.model.Trip;
import my.umt.tms.model.TripStatus;

public record TripResponse(String tripID, String bookingID, LocalDateTime startDateTime,
        LocalDateTime endDateTime, Integer actualParticipants, TripStatus tripStatus) {

    public static TripResponse from(Trip t) {
        return new TripResponse(t.getTripID(), t.getBooking().getBookingID(), t.getStartDateTime(),
                t.getEndDateTime(), t.getActualParticipants(), t.getTripStatus());
    }
}