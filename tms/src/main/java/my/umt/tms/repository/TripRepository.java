package my.umt.tms.repository;

import java.util.Optional;
import my.umt.tms.model.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

// Repository interface for performing database operations on Trip entities.
// JpaRepository provides built-in CRUD operations for managing transport trips.
public interface TripRepository extends JpaRepository<Trip, String> {

    // Retrieves a trip associated with a specific booking ID.
    // Returns an Optional to handle cases where no trip is found.
    Optional<Trip> findByBooking_BookingID(String bookingID);
}
