package my.umt.tms.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import my.umt.tms.model.User;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface DriverLockRepository extends Repository<User, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.staffID = :id")
    Optional<User> findForUpdate(@Param("id") String id);
}
