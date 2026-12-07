package com.example.management_software.service;

import com.example.management_software.domain.model.User;
import com.example.management_software.domain.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public User register(String email, String fullName, String rawPassword) {
        String normalized = email.trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalized)) {
            throw new RuleViolationException("Користувач з такою поштою вже існує");
        }
        return users.save(new User(normalized, encoder.encode(rawPassword), fullName.trim()));
    }
}
