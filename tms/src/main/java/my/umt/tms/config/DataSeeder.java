
package my.umt.tms.config;

// Import the Role and User model classes.
import my.umt.tms.model.Role;
import my.umt.tms.model.User;

// Import the UserRepository to interact with the user database.
import my.umt.tms.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;

// Marks this class as a Spring configuration class.
@Configuration
public class DataSeeder {

    // Creates a CommandLineRunner bean to automatically seed initial user accounts
    // when the Spring Boot application starts.
    @Bean
    CommandLineRunner seedUsers(UserRepository users, PasswordEncoder encoder,
            @Value("${app.seed-password}") String password) {

        return args -> {

            // Create the default Staff test account.
            add(users, encoder, password, "S001", "staff", Role.STAFF);

            // Create the default PTj test account.
            add(users, encoder, password, "P001", "ptj", Role.PTJ);

            // Create the default Transport Officer test account.
            add(users, encoder, password, "T001", "officer", Role.TRANSPORT_OFFICER);

            // Create the default Driver test account.
            add(users, encoder, password, "D001", "driver", Role.DRIVER);
        };
    }

    // Adds a new user account to the database if the specified staff ID
    // does not already exist.
    private void add(UserRepository users, PasswordEncoder encoder, String password,
            String id, String username, Role role) {

        // Check whether the user already exists to prevent duplicate accounts.
        if (users.existsById(id))
            return;

        // Create a new User object.
        User user = new User();

        // Set the user's staff ID.
        user.setStaffID(id);

        // Set the user's login username.
        user.setUsername(username);

        // Set the user's name using the test username.
        user.setName("Test " + username);

        // Encrypt the password before storing it in the database.
        user.setPassword(encoder.encode(password));

        // Assign the appropriate user role.
        user.setRole(role);

        // Set the user's department.
        user.setDepartment("FSKM");

        // Save the new user account into the database.
        users.save(user);
    }
}
