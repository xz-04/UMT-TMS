package my.umt.tms.repository;

import java.util.List;
import my.umt.tms.model.DriverLeave;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DriverLeaveRepository extends JpaRepository<DriverLeave, String> {
    List<DriverLeave> findByDriver_StaffID(String staffID);
}
