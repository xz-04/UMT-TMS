
package my.umt.tms.controller;

// Import Map to store error messages as key-value pairs.
import java.util.Map;

// Import Collectors to combine multiple validation error messages into one string.
import java.util.stream.Collectors;

import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

// Handles exceptions globally for all REST controllers in the application.
@RestControllerAdvice
public class ApiExceptionHandler {

    // Handles validation errors when the submitted request data
    // does not satisfy the validation requirements.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException e) {

        // Retrieves all field validation errors and combines them into one message.
        String message = e.getBindingResult().getFieldErrors().stream()

                // Formats each error using the field name and its corresponding validation
                // message.
                .map(f -> f.getField() + " " + f.getDefaultMessage())

                // Combines multiple validation error messages using a semicolon separator.
                .collect(Collectors.joining("; "));

        // Returns HTTP 400 (Bad Request) together with the validation error message.
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }

    // Handles errors caused by unreadable or incorrectly formatted request data,
    // such as invalid numbers, dates or JSON values.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> unreadable(HttpMessageNotReadableException e) {

        // Returns HTTP 400 (Bad Request) with a message indicating invalid input
        // values.
        return ResponseEntity.badRequest().body(
                Map.of("message", "Invalid value: check your numbers and dates"));
    }

    // Handles ResponseStatusException when a controller or service
    // explicitly throws an exception with a specific HTTP status code.
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> status(ResponseStatusException e) {

        // Returns the original HTTP status code and the corresponding error reason.
        return ResponseEntity.status(e.getStatusCode())
                .body(Map.of("message", String.valueOf(e.getReason())));
    }
}
