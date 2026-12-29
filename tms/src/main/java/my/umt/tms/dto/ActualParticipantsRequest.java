package my.umt.tms.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ActualParticipantsRequest(
        @NotNull(message = "is required") @Positive(message = "must be greater than 0") Integer actualParticipants) {
}