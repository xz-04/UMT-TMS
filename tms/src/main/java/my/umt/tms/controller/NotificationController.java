package my.umt.tms.controller;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import my.umt.tms.service.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;
    private final UserService userService;

    public NotificationController(NotificationService notificationService, UserService userService) {
        this.notificationService = notificationService;
        this.userService = userService;
    }

    record Item(String type, String message, LocalDateTime dateTime) {
    }

    @GetMapping
    List<Item> mine(Principal p) {
        return notificationService.listFor(userService.getByUsername(p.getName())).stream()
                .map(n -> new Item(n.getNotificationType(), n.getMessage(), n.getDateTime()))
                .toList();
    }
}