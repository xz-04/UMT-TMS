package my.umt.tms.dto;

import java.time.*;
import my.umt.tms.model.Booking;

public record BookingResponse(String bookingID, String applicant, String eventName, String eventDetails,
        LocalDate eventDate, LocalTime startTime, LocalDate endDate, LocalTime endTime,
        String pickupLocation, String destination, int expectedParticipants,
        String status, String rejectionReason, String rejectedBy,
        String tripStatus, Integer actualParticipants,
        String tripID, java.time.LocalDateTime participantsSubmittedAt,
        String department, java.util.List<Allocation> allocations) {

    public record Allocation(String plateNo, String vehicleType, int seats, String driverID, String driverName) {
    }

    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getBookingID(), b.getStaff().getName(), b.getEventName(), b.getEventDetails(),
                b.getEventDate(), b.getStartTime(), b.getEndDate(), b.getEndTime(),
                b.getPickupLocation(), b.getDestination(), b.getExpectedParticipants(),
                b.getBookingStatus().name(), b.getRejectionReason(),
                b.getRejectedBy() == null ? null : b.getRejectedBy().getName(),
                b.getTrip() == null ? null : b.getTrip().getTripStatus().name(),
                b.getTrip() == null ? null : b.getTrip().getActualParticipants(),
                b.getTrip() == null ? null : b.getTrip().getTripID(),
                b.getTrip() == null ? null : b.getTrip().getParticipantsSubmittedAt(),
                b.getStaff().getDepartment(),
                b.getTrip() == null ? java.util.List.of() : b.getTrip().getAssignments().stream()
                        .map(a -> new Allocation(a.getVehicle().getPlateNo(), a.getVehicle().getVehicleType(),
                                a.getVehicle().getVehicleCapacity(),
                                a.getDriver().getStaffID(), a.getDriver().getName()))
                        .toList());
    }
}