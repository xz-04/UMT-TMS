
package my.umt.tms.controller;

// Import @Valid to validate incoming request data.
import jakarta.validation.Valid;

// Import validation annotations to ensure the question meets the required conditions.
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Import ChatbotService to handle chatbot-related business logic.
import my.umt.tms.service.ChatbotService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

// Marks this class as a REST controller that handles HTTP requests
// and returns data directly in the response body.
@RestController

// Defines the base URL for all chatbot-related endpoints.
@RequestMapping("/api/chat")

// Restricts access to the chatbot functionality to registered UMT Staff only.
@PreAuthorize("hasRole('STAFF')")
public class ChatController {

    // Stores the ChatbotService object to handle chatbot operations.
    private final ChatbotService chatbot;

    // Constructor injection to provide the ChatbotService dependency.
    public ChatController(ChatbotService chatbot) {
        this.chatbot = chatbot;
    }

    // Defines a request record to receive a question submitted by the user.
    // @NotBlank ensures that the message is not empty or contains only whitespace.
    // @Size limits the message length to a maximum of 500 characters.
    record Question(@NotBlank @Size(max = 500) String message) {
    }

    // Defines a response record to return the chatbot's reply to the user.
    record Answer(String reply) {
    }

    // Handles POST requests to submit a question to the chatbot.
    @PostMapping
    Answer ask(@Valid @RequestBody Question question) {

        // Passes the user's question to the ChatbotService for processing
        // and returns the chatbot's response in an Answer object.
        return new Answer(chatbot.reply(question.message()));
    }
}
