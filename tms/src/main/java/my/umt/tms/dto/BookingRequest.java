package my.umt.tms.dto;

import jakarta.validation.constraints.*;
import java.time.*;

public record BookingRequest(
        @NotBlank(message = "is required") @Size(max = 100) String eventName,
        @NotBlank(message = "is required") @Size(max = 100) String eventDetails,
        @NotNull(message = "is required") @Future(message = "must be a future date") LocalDate eventDate,
        @NotNull(message = "is required") LocalTime startTime,
        @NotNull(message = "is required") LocalDate endDate,
        @NotNull(message = "is required") LocalTime endTime,
        @NotBlank(message = "is required") @Size(max = 100) String pickupLocation,
        @NotBlank(message = "is required") @Size(max = 100) String destination,
        @NotNull(message = "is required") @Positive(message = "must be more than 0") Integer expectedParticipants) {
}