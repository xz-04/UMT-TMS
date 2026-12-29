
package my.umt.tms.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

// Marks this class as a JPA entity that is mapped to a database table.
@Entity

// Automatically generates getter and setter methods for all fields using
// Lombok.
@Getter
@Setter
public class Notification {

    // Defines notificationID as the primary key with a maximum length of 10
    // characters.
    @Id
    @Column(length = 10)
    private String notificationID;

    // Defines a many-to-one relationship between notifications and users.
    // Each notification must be associated with one recipient.
    @ManyToOne(optional = false)
    @JoinColumn(name = "staffID")
    private User recipient;

    // Stores the notification message.
    // This field cannot be null and has a maximum length of 500 characters.
    @Column(nullable = false, length = 500)
    private String message;

    // Stores the category or type of notification.
    // This field cannot be null and has a maximum length of 30 characters.
    @Column(nullable = false, length = 30)
    private String notificationType;

    // Stores the date and time when the notification is recorded.
    // This field cannot be null.
    @Column(nullable = false)
    private LocalDateTime dateTime;
}
