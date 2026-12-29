package my.umt.tms.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import my.umt.tms.model.Vehicle;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface VehicleRepository extends JpaRepository<Vehicle, String> {
    // Locks the row so two requests cannot assign the same vehicle at once
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicle v where v.plateNo = :id")
    Optional<Vehicle> findForUpdate(@Param("id") String id);
}
