package my.umt.tms.repository;

// Import JPA lock mode for controlling concurrent database access.
import jakarta.persistence.LockModeType;
import java.util.Optional;
import my.umt.tms.model.Vehicle;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

// Repository interface for performing database operations on Vehicle entities.
// JpaRepository provides built-in CRUD operations for managing vehicle records.
public interface VehicleRepository extends JpaRepository<Vehicle, String> {

    // Applies a pessimistic write lock to the selected vehicle record.
    // This helps prevent two concurrent transactions from assigning
    // the same vehicle at the same time.
    @Lock(LockModeType.PESSIMISTIC_WRITE)

    // Defines a JPQL query to retrieve a vehicle using its plate number.
    @Query("select v from Vehicle v where v.plateNo = :id")

    // Binds the method parameter 'id' to the query parameter ':id'.
    // Returns the vehicle if found, or an empty Optional otherwise.
    Optional<Vehicle> findForUpdate(@Param("id") String id);
}
