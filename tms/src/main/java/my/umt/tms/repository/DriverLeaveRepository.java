package my.umt.tms.repository;

import java.util.List;
import my.umt.tms.model.DriverLeave;
import org.springframework.data.jpa.repository.JpaRepository;

// Repository interface for performing database operations on DriverLeave entities.
// JpaRepository provides built-in CRUD operations for managing driver leave records.
public interface DriverLeaveRepository extends JpaRepository<DriverLeave, String> {

    // Retrieves all leave records belonging to a specific driver using their staff
    // ID.
    List<DriverLeave> findByDriver_StaffID(String staffID);
}
