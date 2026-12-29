package my.umt.tms.repository;

import java.util.Optional;
import my.umt.tms.model.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripRepository extends JpaRepository<Trip, String> {
    Optional<Trip> findByBooking_BookingID(String bookingID);
}