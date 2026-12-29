
package my.umt.tms.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Marks this class as a JPA entity that is mapped to a database table.
@Entity

// Automatically generates getter and setter methods for all fields using
// Lombok.
@Getter
@Setter
public class Trip {

    // Defines tripID as the primary key with a maximum length of 10 characters.
    @Id
    @Column(length = 10)
    private String tripID;

    // Defines a one-to-one relationship between a trip and a booking.
    // Each trip must be associated with one booking.
    // The bookingID column is unique, ensuring that one booking can only be linked
    // to one trip.
    @OneToOne(optional = false)
    @JoinColumn(name = "bookingID", unique = true)
    private Booking booking;

    // Stores the scheduled starting date and time of the trip.
    // This field cannot be null.
    @Column(nullable = false)
    private LocalDateTime startDateTime;

    // Stores the scheduled ending date and time of the trip.
    // This field cannot be null.
    @Column(nullable = false)
    private LocalDateTime endDateTime;

    // Stores the actual number of participants who attended the trip.
    // This field can be null if the actual participant count has not been
    // submitted.
    private Integer actualParticipants;

    // Stores the date and time when the actual participant count was submitted.
    // This field can be null if the information has not yet been submitted.
    private LocalDateTime participantsSubmittedAt;

    // Defines a one-to-many relationship between a trip and its assignments.
    // All assignments are linked through the "trip" field in the TripAssignment
    // entity.
    // CascadeType.ALL applies persistence operations to the associated assignments.
    // orphanRemoval = true removes assignments that are no longer associated with
    // the trip.
    // FetchType.EAGER loads the assignments together with the trip.
    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private java.util.List<TripAssignment> assignments = new java.util.ArrayList<>();

    // Stores the trip status as a String in the database.
    // Uses AWAITING_ASSIGNMENT as the default status when a new Trip object is
    // created.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private TripStatus tripStatus = TripStatus.AWAITING_ASSIGNMENT;
}
