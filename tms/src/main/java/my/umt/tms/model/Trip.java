package my.umt.tms.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Getter
@Setter
public class Trip {
    @Id
    @Column(length = 10)
    private String tripID;

    @OneToOne(optional = false)
    @JoinColumn(name = "bookingID", unique = true)
    private Booking booking;

    @Column(nullable = false)
    private LocalDateTime startDateTime;

    @Column(nullable = false)
    private LocalDateTime endDateTime;

    private Integer actualParticipants;

    private LocalDateTime participantsSubmittedAt;

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private java.util.List<TripAssignment> assignments = new java.util.ArrayList<>();

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private TripStatus tripStatus = TripStatus.AWAITING_ASSIGNMENT;
}