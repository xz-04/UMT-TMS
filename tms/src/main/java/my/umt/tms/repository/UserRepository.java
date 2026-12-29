package my.umt.tms.repository;

import java.util.List;
import java.util.Optional;
import my.umt.tms.model.Role;
import my.umt.tms.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByUsername(String username);

    List<User> findByRole(Role role);
}