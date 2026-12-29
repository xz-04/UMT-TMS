package my.umt.tms.repository;

import jakarta.persistence.LockModeType;
import java.util.*;
import my.umt.tms.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, String> {
    List<Booking> findByStaff_StaffID(String staffID);

    List<Booking> findByBookingStatus(BookingStatus status);

    List<Booking> findByBookingStatusAndStaff_Department(BookingStatus status, String department);

    List<Booking> findByStaff_Department(String department);

    // Locks the row so two reviews cannot happen at the same time
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.bookingID = :id")
    Optional<Booking> findForUpdate(@Param("id") String id);
}