package my.umt.tms.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;

@Entity
@Getter
@Setter
public class DriverLeave {
    @Id
    @Column(length = 10)
    private String leaveID;

    @ManyToOne(optional = false)
    @JoinColumn(name = "driverID")
    private User driver;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    public boolean overlaps(Trip trip) {
        return !trip.getStartDateTime().toLocalDate().isAfter(endDate)
                && !trip.getEndDateTime().toLocalDate().isBefore(startDate);
    }
}
