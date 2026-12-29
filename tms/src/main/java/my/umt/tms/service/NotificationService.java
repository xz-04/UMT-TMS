package my.umt.tms.service;

import java.time.LocalDateTime;
import java.util.List;
import my.umt.tms.model.*;
import my.umt.tms.repository.NotificationRepository;
import org.springframework.stereotype.Service;

// Marks this class as a Spring service component.
// It contains the business logic for managing notifications.
@Service
public class NotificationService {

    // Repository used to save and retrieve notification records.
    private final NotificationRepository notifications;

    // Constructor injection to provide the NotificationRepository dependency.
    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    // Creates and saves a notification for the specified recipient.
    public void send(User recipient, String type, String message) {

        // Creates a new Notification object.
        Notification n = new Notification();

        // Generates a unique notification ID with the "N" prefix.
        n.setNotificationID(Ids.next("N"));

        // Sets the user who will receive the notification.
        n.setRecipient(recipient);

        // Sets the notification category or type.
        n.setNotificationType(type);

        // Sets the notification message.
        n.setMessage(message);

        // Records the current date and time when the notification is created.
        n.setDateTime(LocalDateTime.now());

        // Saves the notification record in the database.
        notifications.save(n);
    }

    // Retrieves all notifications belonging to the specified user,
    // ordered from the newest notification to the oldest.
    public List<Notification> listFor(User user) {
        return notifications.findByRecipient_StaffIDOrderByDateTimeDesc(user.getStaffID());
    }
}
