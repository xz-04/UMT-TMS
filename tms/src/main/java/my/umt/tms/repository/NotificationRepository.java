package my.umt.tms.repository;

import java.util.List;
import my.umt.tms.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

// Repository interface for performing database operations on Notification entities.
// JpaRepository provides built-in CRUD operations for managing notifications.
public interface NotificationRepository extends JpaRepository<Notification, String> {

    // Retrieves all notifications belonging to a specific recipient.
    // The results are sorted by date and time in descending order,
    // so the most recent notifications appear first.
    List<Notification> findByRecipient_StaffIDOrderByDateTimeDesc(String staffID);
}
