package my.umt.tms.repository;

import java.util.List;
import my.umt.tms.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    List<Notification> findByRecipient_StaffIDOrderByDateTimeDesc(String staffID);
}