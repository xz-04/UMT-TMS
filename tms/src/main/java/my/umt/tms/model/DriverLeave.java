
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
public class DriverLeave {

    // Defines leaveID as the primary key with a maximum length of 10 characters.
    @Id
    @Column(length = 10)
    private String leaveID;

    // Defines a many-to-one relationship between driver leave records and users.
    // Each leave record must be associated with one driver.
    @ManyToOne(optional = false)
    @JoinColumn(name = "driverID")
    private User driver;

    // Stores the starting date of the driver's leave.
    // This field cannot be null.
    @Column(nullable = false)
    private LocalDate startDate;

    // Stores the ending date of the driver's leave.
    // This field cannot be null.
    @Column(nullable = false)
    private LocalDate endDate;

    // Checks whether the driver's leave period overlaps with a scheduled trip.
    public boolean overlaps(Trip trip) {

        // Returns true if the trip's date range intersects the driver's leave period.
        // Returns false if the trip is entirely before or after the leave period.
        return !trip.getStartDateTime().toLocalDate().isAfter(endDate)
                && !trip.getEndDateTime().toLocalDate().isBefore(startDate);
    }
}
