
package my.umt.tms.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;

// Marks this class as a JPA entity that is mapped to a database table.
@Entity

// Automatically generates getter and setter methods for all fields using
// Lombok.
@Getter
@Setter
public class TripAssignment {

    // Defines assignmentID as the primary key with a maximum length of 10
    // characters.
    @Id
    @Column(length = 10)
    private String assignmentID;

    // Defines a many-to-one relationship between trip assignments and trips.
    // Each assignment must be associated with one trip.
    @ManyToOne(optional = false)
    @JoinColumn(name = "tripID")
    private Trip trip;

    // Defines a many-to-one relationship between trip assignments and vehicles.
    // Each assignment must be associated with one vehicle.
    @ManyToOne(optional = false)
    @JoinColumn(name = "plateNo")
    private Vehicle vehicle;

    // Defines a many-to-one relationship between trip assignments and users.
    // Each assignment must be associated with one driver.
    @ManyToOne(optional = false)
    @JoinColumn(name = "driverID")
    private User driver;

    // Stores the date when the vehicle and driver assignment is created.
    // Uses the current date as the default value when a new object is created.
    @Column(nullable = false)
    private LocalDate assignedDate = LocalDate.now();
}
