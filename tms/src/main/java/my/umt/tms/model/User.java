
package my.umt.tms.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Marks this class as a JPA entity mapped to a database table.
@Entity

// Specifies the database table name as "users".
@Table(name = "users")

// Automatically generates getter and setter methods for all fields using
// Lombok.
@Getter
@Setter
public class User {

    // Defines staffID as the primary key with a maximum length of 10 characters.
    @Id
    @Column(length = 10)
    private String staffID;

    // Stores the user's unique username.
    // This field cannot be null and has a maximum length of 30 characters.
    @Column(nullable = false, unique = true, length = 30)
    private String username;

    // Stores the user's password.
    // This field cannot be null.
    // Passwords should be stored as securely hashed values, not plain text.
    @Column(nullable = false)
    private String password;

    // Stores the user's full name.
    // This field cannot be null and has a maximum length of 100 characters.
    @Column(nullable = false, length = 100)
    private String name;

    // Stores the user's role as a String in the database.
    // The role is used to determine the user's access permissions in UMT-TMS.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private Role role;

    // Stores the department to which the user belongs.
    // This field cannot be null and has a maximum length of 100 characters.
    @Column(nullable = false, length = 100)
    private String department;
}
