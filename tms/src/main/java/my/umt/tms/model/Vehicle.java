
package my.umt.tms.model;

import jakarta.persistence.*;
import lombok.*;

// Marks this class as a JPA entity mapped to a database table.
@Entity

// Automatically generates getter and setter methods for all fields using
// Lombok.
@Getter
@Setter
public class Vehicle {

    // Defines plateNo as the primary key with a maximum length of 10 characters.
    @Id
    @Column(length = 10)
    private String plateNo;

    // Stores additional information or description about the vehicle.
    // This field has a maximum length of 255 characters.
    @Column(length = 255)
    private String description;

    // Stores the type or category of the vehicle.
    // This field cannot be null and has a maximum length of 20 characters.
    @Column(nullable = false, length = 20)
    private String vehicleType;

    // Stores the maximum number of passengers the vehicle can accommodate.
    // This field cannot be null.
    @Column(nullable = false)
    private int vehicleCapacity;

    // Stores the current availability or maintenance status of the vehicle.
    // Uses AVAILABLE as the default status when a new Vehicle object is created.
    // Possible values include AVAILABLE and UNDER_MAINTENANCE.
    @Column(nullable = false, length = 20)
    private String vehicleStatus = "AVAILABLE";
}
