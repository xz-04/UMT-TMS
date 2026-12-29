package my.umt.tms.dto;

import jakarta.validation.constraints.*;

public record ReviewRequest(
        @NotNull(message = "is required") Boolean approve,
        @Size(max = 255) String reason) {
}