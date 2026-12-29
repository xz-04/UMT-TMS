
package my.umt.tms.controller;

// Import Principal to retrieve the currently authenticated user's identity.
import java.security.Principal;

// Import LocalDateTime to handle notification date and time information.
import java.time.LocalDateTime;

// Import List to handle a collection of notification records.
import java.util.List;

// Import service classes to handle notification and user-related operations.
import my.umt.tms.service.*;

import org.springframework.web.bind.annotation.*;

// Marks this class as a REST controller that handles HTTP requests
// and returns data directly in the response body.
@RestController

// Defines the base URL for all notification-related endpoints.
@RequestMapping("/api/notifications")
public class NotificationController {

    // Stores the NotificationService object to handle notification-related
    // operations.
    private final NotificationService notificationService;

    // Stores the UserService object to retrieve user account information.
    private final UserService userService;

    // Constructor injection to provide the required service dependencies.
    public NotificationController(NotificationService notificationService, UserService userService) {
        this.notificationService = notificationService;
        this.userService = userService;
    }

    // Defines a response record containing the notification type, message and
    // date/time.
    record Item(String type, String message, LocalDateTime dateTime) {
    }

    // Handles GET requests to retrieve notifications belonging to the currently
    // authenticated user.
    @GetMapping
    List<Item> mine(Principal p) {

        // Retrieves the current user's account using the authenticated username.
        // Fetches the user's notifications and converts each notification entity
        // into an Item response containing only the required information.
        return notificationService.listFor(userService.getByUsername(p.getName())).stream()
                .map(n -> new Item(n.getNotificationType(), n.getMessage(), n.getDateTime()))
                .toList();
    }
}
