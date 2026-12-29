package my.umt.tms.config;

import my.umt.tms.model.Role;
import my.umt.tms.model.User;
import my.umt.tms.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedUsers(UserRepository users, PasswordEncoder encoder,
            @Value("${app.seed-password}") String password) {
        return args -> {
            add(users, encoder, password, "S001", "staff", Role.STAFF);
            add(users, encoder, password, "P001", "ptj", Role.PTJ);
            add(users, encoder, password, "T001", "officer", Role.TRANSPORT_OFFICER);
            add(users, encoder, password, "D001", "driver", Role.DRIVER);
        };
    }

    private void add(UserRepository users, PasswordEncoder encoder, String password,
            String id, String username, Role role) {
        if (users.existsById(id))
            return;
        User user = new User();
        user.setStaffID(id);
        user.setUsername(username);
        user.setName("Test " + username);
        user.setPassword(encoder.encode(password));
        user.setRole(role);
        user.setDepartment("FSKM");
        users.save(user);
    }
}