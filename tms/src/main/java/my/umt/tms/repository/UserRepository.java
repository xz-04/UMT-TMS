package my.umt.tms.repository;

import java.util.List;
import java.util.Optional;
import my.umt.tms.model.Role;
import my.umt.tms.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

// Repository interface for performing database operations on User entities.
// JpaRepository provides built-in CRUD operations for managing user records.
public interface UserRepository extends JpaRepository<User, String> {

    // Retrieves a user account using the provided username.
    // Returns an Optional to handle cases where the username does not exist.
    Optional<User> findByUsername(String username);

    // Retrieves all users assigned to a specific system role.
    // For example, STAFF, PTJ, TRANSPORT_OFFICER or DRIVER.
    List<User> findByRole(Role role);
}
