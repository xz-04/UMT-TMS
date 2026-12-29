
package my.umt.tms.controller;

// Import Principal to retrieve the currently authenticated user's identity.
import java.security.Principal;

// Import the User model to access user information stored in the database.
import my.umt.tms.model.User;

// Import UserService to retrieve user account information.
import my.umt.tms.service.UserService;

import org.springframework.web.bind.annotation.*;

// Marks this class as a REST controller that handles HTTP requests
// and returns data directly in the response body.
@RestController

// Defines the base URL for all endpoints in this controller.
@RequestMapping("/api")
public class AuthController {

    // Stores the UserService object to handle user-related operations.
    private final UserService userService;

    // Constructor injection to provide the UserService dependency.
    public AuthController(UserService userService) {
        this.userService = userService;
    }

    // Defines a response record containing selected user information.
    // The User object is not returned directly to prevent exposing sensitive data,
    // such as the stored password hash.
    record Me(String staffID, String name, String role) {
    }

    // Handles GET requests to retrieve information about the currently
    // authenticated user.
    @GetMapping("/me")
    Me me(Principal principal) {

        // Retrieves the username of the currently authenticated user
        // and uses it to find the corresponding user account.
        User u = userService.getByUsername(principal.getName());

        // Returns the user's staff ID, name and assigned role.
        // Sensitive information, such as the password hash, is excluded.
        return new Me(u.getStaffID(), u.getName(), u.getRole().name());
    }
}
