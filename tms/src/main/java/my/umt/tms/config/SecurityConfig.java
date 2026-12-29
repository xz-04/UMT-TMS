
package my.umt.tms.config;

// Import the UserRepository to retrieve user account information from the database.
import my.umt.tms.repository.UserRepository;

import org.springframework.context.annotation.*;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

// Marks this class as a Spring configuration class.
// Enables method-level security to control access to specific methods based on user roles.
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    // Defines a PasswordEncoder bean to encrypt user passwords using BCrypt.
    // This ensures that passwords are stored securely in the database.
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Configures the application's HTTP security settings.
    // Defines authentication requirements and enables HTTP Basic authentication.
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        // Development only: CSRF protection is disabled for testing purposes.
        // Review authentication and CSRF settings before deploying the application.
        return http

                // Disables Cross-Site Request Forgery (CSRF) protection.
                .csrf(csrf -> csrf.disable())

                // Requires users to authenticate before accessing any application endpoint.
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().authenticated())

                // Enables HTTP Basic authentication using the default configuration.
                .httpBasic(Customizer.withDefaults())

                // Builds and returns the security filter chain.
                .build();
    }

    // Defines a UserDetailsService bean to retrieve user authentication details
    // from the database during the login process.
    @Bean
    UserDetailsService userDetailsService(UserRepository users) {

        // Searches for a user account using the provided username.
        return username -> users.findByUsername(username)

                // Converts the retrieved database user into a Spring Security UserDetails
                // object.
                .map(u -> User.withUsername(u.getUsername())

                        // Retrieves the encrypted password stored in the database.
                        .password(u.getPassword())

                        // Assigns the user's role for role-based access control (RBAC).
                        .roles(u.getRole().name())

                        // Builds the UserDetails object required by Spring Security.
                        .build())

                // Throws an exception if the specified username does not exist.
                .orElseThrow(() -> new UsernameNotFoundException(username));
    }
}
