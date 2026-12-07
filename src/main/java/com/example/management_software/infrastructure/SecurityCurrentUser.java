package com.example.management_software.infrastructure;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class SecurityCurrentUser implements CurrentUser {

    private final UserRepository users;

    public SecurityCurrentUser(UserRepository users) {
        this.users = users;
    }

    @Override
    public Optional<User> find() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return users.findByEmailIgnoreCase(auth.getName());
    }
}
