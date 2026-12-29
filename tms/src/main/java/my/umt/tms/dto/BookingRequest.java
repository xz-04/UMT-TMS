
package my.umt.tms.dto;

import jakarta.validation.constraints.*;
import java.time.*;

// DTO record for receiving transport booking details from the client.
public record BookingRequest(

                // Ensures the event name is provided and does not exceed 100 characters.
                @NotBlank(message = "is required") @Size(max = 100) String eventName,

                // Ensures the event details are provided and do not exceed 100 characters.
                @NotBlank(message = "is required") @Size(max = 100) String eventDetails,

                // Ensures the event date is provided and must be a future date.
                @NotNull(message = "is required") @Future(message = "must be a future date") LocalDate eventDate,

                // Ensures the event starting time is provided.
                @NotNull(message = "is required") LocalTime startTime,

                // Ensures the event ending date is provided.
                @NotNull(message = "is required") LocalDate endDate,

                // Ensures the event ending time is provided.
                @NotNull(message = "is required") LocalTime endTime,

                // Ensures the pickup location is provided and does not exceed 100 characters.
                @NotBlank(message = "is required") @Size(max = 100) String pickupLocation,

                // Ensures the event destination is provided and does not exceed 100 characters.
                @NotBlank(message = "is required") @Size(max = 100) String destination,

                // Ensures the expected participant count is provided and greater than zero.
                @NotNull(message = "is required") @Positive(message = "must be more than 0") Integer expectedParticipants

) {
}
