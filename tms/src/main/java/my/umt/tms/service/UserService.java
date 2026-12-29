package my.umt.tms.service;

import my.umt.tms.model.User;
import my.umt.tms.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    public User getByUsername(String username) {
        return users.findByUsername(username).orElseThrow();
    }
}