package my.umt.tms.service;

import my.umt.tms.model.User;
import my.umt.tms.repository.UserRepository;
import org.springframework.stereotype.Service;

// Marks this class as a Spring service component.
// It contains the business logic for retrieving user information.
@Service
public class UserService {

    // Repository used to access user records in the database.
    private final UserRepository users;

    // Constructor injection to provide the UserRepository dependency.
    public UserService(UserRepository users) {
        this.users = users;
    }

    // Retrieves a user record using the specified username.
    public User getByUsername(String username) {

        // Searches for the user by username.
        // Returns the user if found; otherwise, throws an exception.
        return users.findByUsername(username).orElseThrow();
    }
}
