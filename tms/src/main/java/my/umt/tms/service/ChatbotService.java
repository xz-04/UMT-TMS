package my.umt.tms.service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class ChatbotService {
    private static final String FALLBACK = "The assistant is unavailable right now. Please try again later.";
    private static final String GUIDE = """
            You help UMT staff use the transport booking system. Steps: New Booking to apply;
            Pusat Tanggungjawab reviews first, then the Transport Officer. My Bookings shows status.
            An approved trip can be cancelled only before the trip day. Submit the actual number of
            participants before the trip. You cannot see booking records. Answer briefly in plain text.
            """;

    private final RestClient client;
    private final String key;
    private final String model;

    public ChatbotService(@Value("${gemini.api-key:}") String key,
            @Value("${gemini.model:gemini-3.8-flash}") String model) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.client = RestClient.builder().requestFactory(factory)
                .baseUrl("https://generativelanguage.googleapis.com/v1beta").build();
        this.key = key;
        this.model = model;
    }

    public String reply(String message) {
        if (key.isBlank()) {
            return FALLBACK;
        }
        try {
            Map<?, ?> res = client.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", key)
                    .body(Map.of(
                            "systemInstruction", Map.of("parts", List.of(Map.of("text", GUIDE))),
                            "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", message))))))
                    .retrieve()
                    .body(Map.class);
            Map<?, ?> candidate = (Map<?, ?>) ((List<?>) res.get("candidates")).get(0);
            List<?> parts = (List<?>) ((Map<?, ?>) candidate.get("content")).get("parts");
            return (String) ((Map<?, ?>) parts.get(0)).get("text");
        } catch (RuntimeException e) {
            return FALLBACK;
        }
    }
}
