package my.umt.tms.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Getter
@Setter
public class Notification {
    @Id
    @Column(length = 10)
    private String notificationID;

    @ManyToOne(optional = false)
    @JoinColumn(name = "staffID")
    private User recipient;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false, length = 30)
    private String notificationType;

    @Column(nullable = false)
    private LocalDateTime dateTime;
}