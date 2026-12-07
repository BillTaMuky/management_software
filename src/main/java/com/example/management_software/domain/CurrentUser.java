package com.example.management_software.domain;

import com.example.management_software.domain.model.User;

import java.util.Optional;

public interface CurrentUser {

    Optional<User> find();

    default User get() {
        return find().orElseThrow(() -> new IllegalStateException("Користувач не автентифікований"));
    }
}
