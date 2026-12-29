package my.umt.tms.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;

@Entity
@Getter
@Setter
public class TripAssignment {
    @Id
    @Column(length = 10)
    private String assignmentID;

    @ManyToOne(optional = false)
    @JoinColumn(name = "tripID")
    private Trip trip;

    @ManyToOne(optional = false)
    @JoinColumn(name = "plateNo")
    private Vehicle vehicle;

    @ManyToOne(optional = false)
    @JoinColumn(name = "driverID")
    private User driver;

    @Column(nullable = false)
    private LocalDate assignedDate = LocalDate.now();
}
