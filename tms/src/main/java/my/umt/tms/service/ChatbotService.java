
package my.umt.tms.service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

// Marks this class as a Spring service component.
// Handles communication between UMT-TMS and the Gemini AI API.
@Service
public class ChatbotService {

    // Default response returned when the chatbot service is unavailable.
    private static final String FALLBACK = "The assistant is unavailable right now. Please try again later.";

    // Defines the chatbot's role, instructions and scope of assistance.
    // These instructions guide the AI when responding to user questions.
    private static final String GUIDE = """
            You help UMT staff use the transport booking system. Steps: New Booking to apply;
            Pusat Tanggungjawab reviews first, then the Transport Officer. My Bookings shows status.
            An approved trip can be cancelled only before the trip day. Submit the actual number of
            participants before the trip. You cannot see booking records. Answer briefly in plain text.
            """;

    // RestClient used to send HTTP requests to the Gemini API.
    private final RestClient client;

    // Stores the Gemini API key used for authentication.
    private final String key;

    // Stores the Gemini AI model name used to generate responses.
    private final String model;

    // Constructor for initializing the API configuration and HTTP client.
    // @Value retrieves the API key and model name from application configuration.
    public ChatbotService(@Value("${gemini.api-key:}") String key,
            @Value("${gemini.model:gemini-3.8-flash}") String model) {

        // Creates an HTTP request factory to configure connection and read timeouts.
        var factory = new SimpleClientHttpRequestFactory();

        // Sets the maximum time allowed to establish a connection to the API.
        factory.setConnectTimeout(Duration.ofSeconds(5));

        // Sets the maximum time allowed to receive a response from the API.
        factory.setReadTimeout(Duration.ofSeconds(20));

        // Builds the REST client with the configured request factory
        // and Gemini API base URL.
        this.client = RestClient.builder().requestFactory(factory)
                .baseUrl("https://generativelanguage.googleapis.com/v1beta").build();

        // Stores the API key and selected model name.
        this.key = key;
        this.model = model;
    }

    // Sends a user's message to the Gemini API and returns the generated response.
    public String reply(String message) {

        // Checks whether the API key is configured.
        // Returns the fallback message if no API key is available.
        if (key.isBlank()) {
            return FALLBACK;
        }

        try {

            // Sends a POST request to the Gemini generateContent endpoint.
            // Includes the API key in the request header and sends the chatbot
            // instructions together with the user's message.
            Map<?, ?> res = client.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", key)
                    .body(Map.of(
                            // Provides the chatbot's system instructions.
                            "systemInstruction", Map.of("parts", List.of(Map.of("text", GUIDE))),

                            // Provides the user's message as the conversation content.
                            "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", message))))))
                    .retrieve()

                    // Converts the API response body into a Java Map.
                    .body(Map.class);

            // Retrieves the first generated candidate from the API response.
            Map<?, ?> candidate = (Map<?, ?>) ((List<?>) res.get("candidates")).get(0);

            // Retrieves the content parts from the selected candidate.
            List<?> parts = (List<?>) ((Map<?, ?>) candidate.get("content")).get("parts");

            // Extracts and returns the generated text response.
            return (String) ((Map<?, ?>) parts.get(0)).get("text");

        } catch (RuntimeException e) {

            // Returns a fallback response if an API request or response
            // processing operation fails.
            return FALLBACK;
        }
    }
}
