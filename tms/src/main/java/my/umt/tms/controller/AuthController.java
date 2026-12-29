package my.umt.tms.controller;

import java.security.Principal;
import my.umt.tms.model.User;
import my.umt.tms.service.UserService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    // Never return the User object itself: it contains the password hash
    record Me(String staffID, String name, String role) {
    }

    @GetMapping("/me")
    Me me(Principal principal) {
        User u = userService.getByUsername(principal.getName());
        return new Me(u.getStaffID(), u.getName(), u.getRole().name());
    }
}