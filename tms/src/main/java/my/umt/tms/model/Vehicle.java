package my.umt.tms.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
public class Vehicle {
    @Id
    @Column(length = 10)
    private String plateNo;

    @Column(length = 255)
    private String description;

    @Column(nullable = false, length = 20)
    private String vehicleType;

    @Column(nullable = false)
    private int vehicleCapacity;

    // AVAILABLE or UNDER_MAINTENANCE
    @Column(nullable = false, length = 20)
    private String vehicleStatus = "AVAILABLE";
}
