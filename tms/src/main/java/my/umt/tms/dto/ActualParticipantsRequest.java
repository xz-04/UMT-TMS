
package my.umt.tms.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// DTO record for receiving the actual participant count from a request.
public record ActualParticipantsRequest(

                // Ensures that the actual participant count is provided.
                @NotNull(message = "is required")

                // Ensures that the participant count must be greater than zero.
                @Positive(message = "must be greater than 0") Integer actualParticipants

) {
}
