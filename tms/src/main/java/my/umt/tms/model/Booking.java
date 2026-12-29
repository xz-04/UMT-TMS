
package my.umt.tms.model;

import jakarta.persistence.*;
import java.time.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Marks this class as a JPA entity that is mapped to a database table.
@Entity

// Automatically generates getter and setter methods for all fields using
// Lombok.
@Getter
@Setter
public class Booking {

    // Defines bookingID as the primary key with a maximum length of 10 characters.
    @Id
    @Column(length = 10)
    private String bookingID;

    // Defines a many-to-one relationship between bookings and users.
    // Each booking must be associated with one staff member.
    @ManyToOne(optional = false)
    @JoinColumn(name = "staffID")
    private User staff;

    // Stores the name of the event with a maximum length of 100 characters.
    @Column(length = 100)
    private String eventName;

    // Stores the event ending date.
    private LocalDate endDate;

    // Stores the event details.
    // This field cannot be null and has a maximum length of 100 characters.
    @Column(nullable = false, length = 100)
    private String eventDetails;

    // Stores the event starting date.
    // This field cannot be null.
    @Column(nullable = false)
    private LocalDate eventDate;

    // Stores the event starting time.
    // This field cannot be null.
    @Column(nullable = false)
    private LocalTime startTime;

    // Stores the event ending time.
    // This field cannot be null.
    @Column(nullable = false)
    private LocalTime endTime;

    // Stores the pickup location.
    // This field cannot be null and has a maximum length of 100 characters.
    @Column(nullable = false, length = 100)
    private String pickupLocation;

    // Stores the event destination.
    // This field cannot be null and has a maximum length of 100 characters.
    @Column(nullable = false, length = 100)
    private String destination;

    // Stores the expected number of participants for the event.
    // This field cannot be null because it uses the primitive int data type.
    @Column(nullable = false)
    private int expectedParticipants;

    // Stores the booking status as a String in the database.
    // Uses PENDING as the default status when a new Booking object is created.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private BookingStatus bookingStatus = BookingStatus.PENDING;

    // Stores the reason provided when a booking is rejected.
    private String rejectionReason;

    // Defines a many-to-one relationship with the User entity.
    // Stores the user who rejected the booking, if applicable.
    @ManyToOne
    @JoinColumn(name = "rejectedBy")
    private User rejectedBy;

    // Defines the inverse side of a one-to-one relationship with the Trip entity.
    // A booking can have one associated trip.
    @OneToOne(mappedBy = "booking")
    private Trip trip;

    // Returns the event name.
    // If eventName is null (for older bookings), eventDetails is returned instead.
    public String getEventName() {
        return eventName != null ? eventName : eventDetails;
    }

    // Returns the event ending date.
    // If endDate is null (for older bookings), eventDate is returned instead.
    public LocalDate getEndDate() {
        return endDate != null ? endDate : eventDate;
    }
}
