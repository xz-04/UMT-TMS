package my.umt.tms.service;

import java.time.LocalDateTime;
import java.util.List;
import my.umt.tms.model.*;
import my.umt.tms.repository.NotificationRepository;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public void send(User recipient, String type, String message) {
        Notification n = new Notification();
        n.setNotificationID(Ids.next("N"));
        n.setRecipient(recipient);
        n.setNotificationType(type);
        n.setMessage(message);
        n.setDateTime(LocalDateTime.now());
        notifications.save(n);
    }

    public List<Notification> listFor(User user) {
        return notifications.findByRecipient_StaffIDOrderByDateTimeDesc(user.getStaffID());
    }
}