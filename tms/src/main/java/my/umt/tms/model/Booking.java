package my.umt.tms.model;

import jakarta.persistence.*;
import java.time.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Getter
@Setter
public class Booking {
    @Id
    @Column(length = 10)
    private String bookingID;

    @ManyToOne(optional = false)
    @JoinColumn(name = "staffID")
    private User staff;

    @Column(length = 100)
    private String eventName;

    private LocalDate endDate;

    @Column(nullable = false, length = 100)
    private String eventDetails;

    @Column(nullable = false)
    private LocalDate eventDate;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Column(nullable = false, length = 100)
    private String pickupLocation;

    @Column(nullable = false, length = 100)
    private String destination;

    @Column(nullable = false)
    private int expectedParticipants;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private BookingStatus bookingStatus = BookingStatus.PENDING;

    private String rejectionReason;

    @ManyToOne
    @JoinColumn(name = "rejectedBy")
    private User rejectedBy;

    @OneToOne(mappedBy = "booking")
    private Trip trip;

    // Bookings made before these fields existed have no value stored
    public String getEventName() {
        return eventName != null ? eventName : eventDetails;
    }

    public LocalDate getEndDate() {
        return endDate != null ? endDate : eventDate;
    }
}