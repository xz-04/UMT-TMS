
package my.umt.tms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Marks this class as the main Spring Boot application class.
// Enables Spring Boot auto-configuration, component scanning
// and configuration support.
@SpringBootApplication
public class TmsApplication {

	// Main method that serves as the entry point of the application.
	public static void main(String[] args) {

		// Starts the Spring Boot application and initializes
		// the application context.
		SpringApplication.run(TmsApplication.class, args);
	}

}
