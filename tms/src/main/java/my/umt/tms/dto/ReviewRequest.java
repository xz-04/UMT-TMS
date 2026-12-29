
package my.umt.tms.dto;

import jakarta.validation.constraints.*;

// DTO record for receiving booking review decisions.
public record ReviewRequest(

                // Ensures that an approval decision is provided (true or false).
                @NotNull(message = "is required") Boolean approve,

                // Limits the rejection reason to a maximum of 255 characters.
                @Size(max = 255) String reason

) {
}
