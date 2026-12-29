
package my.umt.tms.dto;

import java.time.*;
import my.umt.tms.model.Booking;

// DTO record for returning transport booking information to the client.
public record BookingResponse(
                String bookingID,
                String applicant,
                String eventName,
                String eventDetails,
                LocalDate eventDate,
                LocalTime startTime,
                LocalDate endDate,
                LocalTime endTime,
                String pickupLocation,
                String destination,
                int expectedParticipants,
                String status,
                String rejectionReason,
                String rejectedBy,
                String tripStatus,
                Integer actualParticipants,
                String tripID,
                java.time.LocalDateTime participantsSubmittedAt,
                String department,
                java.util.List<Allocation> allocations) {

        // Nested record for storing the vehicle and driver allocation details.
        public record Allocation(
                        String plateNo,
                        String vehicleType,
                        int seats,
                        String driverID,
                        String driverName) {
        }

        // Converts a Booking entity into a BookingResponse DTO.
        public static BookingResponse from(Booking b) {

                return new BookingResponse(
                                // Retrieves the booking ID and applicant's name.
                                b.getBookingID(),
                                b.getStaff().getName(),

                                // Retrieves the event details and schedule.
                                b.getEventName(),
                                b.getEventDetails(),
                                b.getEventDate(),
                                b.getStartTime(),
                                b.getEndDate(),
                                b.getEndTime(),

                                // Retrieves the pickup location, destination, and expected participants.
                                b.getPickupLocation(),
                                b.getDestination(),
                                b.getExpectedParticipants(),

                                // Converts the booking status enum into a String.
                                b.getBookingStatus().name(),

                                // Retrieves the rejection reason and the name of the staff member who rejected
                                // it.
                                b.getRejectionReason(),
                                b.getRejectedBy() == null ? null : b.getRejectedBy().getName(),

                                // Retrieves trip information if a trip has been created.
                                // Returns null when the booking has no associated trip.
                                b.getTrip() == null ? null : b.getTrip().getTripStatus().name(),
                                b.getTrip() == null ? null : b.getTrip().getActualParticipants(),
                                b.getTrip() == null ? null : b.getTrip().getTripID(),
                                b.getTrip() == null ? null : b.getTrip().getParticipantsSubmittedAt(),

                                // Retrieves the applicant's department.
                                b.getStaff().getDepartment(),

                                // Retrieves all vehicle-driver allocations associated with the trip.
                                // Returns an empty list when no trip has been created.
                                b.getTrip() == null ? java.util.List.of()
                                                : b.getTrip().getAssignments().stream()
                                                                // Converts each assignment into an Allocation response
                                                                // object.
                                                                .map(a -> new Allocation(
                                                                                a.getVehicle().getPlateNo(),
                                                                                a.getVehicle().getVehicleType(),
                                                                                a.getVehicle().getVehicleCapacity(),
                                                                                a.getDriver().getStaffID(),
                                                                                a.getDriver().getName()))
                                                                // Collects the allocation objects into a list.
                                                                .toList());
        }
}
