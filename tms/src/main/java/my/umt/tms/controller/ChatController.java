package my.umt.tms.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import my.umt.tms.service.ChatbotService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@PreAuthorize("hasRole('STAFF')")
public class ChatController {
    private final ChatbotService chatbot;

    public ChatController(ChatbotService chatbot) {
        this.chatbot = chatbot;
    }

    record Question(@NotBlank @Size(max = 500) String message) {
    }

    record Answer(String reply) {
    }

    @PostMapping
    Answer ask(@Valid @RequestBody Question question) {
        return new Answer(chatbot.reply(question.message()));
    }
}
