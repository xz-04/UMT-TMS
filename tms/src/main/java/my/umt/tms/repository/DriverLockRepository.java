
package my.umt.tms.repository;

// Import JPA lock mode for controlling concurrent database access.
import jakarta.persistence.LockModeType;
import java.util.Optional;
import my.umt.tms.model.User;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

// Repository interface for accessing User entities with locking functionality.
// Only the repository methods declared in this interface are exposed.
public interface DriverLockRepository extends Repository<User, String> {

    // Applies a pessimistic write lock to the selected driver record.
    // This helps prevent concurrent transactions from modifying or allocating
    // the same driver simultaneously.
    @Lock(LockModeType.PESSIMISTIC_WRITE)

    // Defines a JPQL query to retrieve a user using their staff ID.
    @Query("select u from User u where u.staffID = :id")

    // Binds the method parameter 'id' to the query parameter ':id'.
    // Returns the driver record if found, or an empty Optional otherwise.
    Optional<User> findForUpdate(@Param("id") String id);
}
