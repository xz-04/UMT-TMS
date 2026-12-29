package my.umt.tms.repository;

// Import JPA lock mode for controlling concurrent database access.
import jakarta.persistence.LockModeType;
import java.util.*;
import my.umt.tms.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

// Repository interface for performing database operations on Booking entities.
// JpaRepository provides built-in CRUD operations and pagination support.
public interface BookingRepository extends JpaRepository<Booking, String> {

    // Retrieves all bookings submitted by a specific staff member.
    List<Booking> findByStaff_StaffID(String staffID);

    // Retrieves bookings based on their current booking status.
    List<Booking> findByBookingStatus(BookingStatus status);

    // Retrieves bookings with a specific status belonging to a particular
    // department.
    List<Booking> findByBookingStatusAndStaff_Department(
            BookingStatus status, String department);

    // Retrieves all bookings submitted by staff from a specific department.
    List<Booking> findByStaff_Department(String department);

    // Locks the selected booking record to prevent concurrent transactions
    // from modifying or reviewing the same booking at the same time.
    @Lock(LockModeType.PESSIMISTIC_WRITE)

    // Defines a JPQL query to retrieve a booking using its booking ID.
    @Query("select b from Booking b where b.bookingID = :id")

    // Binds the method parameter 'id' to the query parameter ':id'.
    Optional<Booking> findForUpdate(@Param("id") String id);
}
