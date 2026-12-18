package com.hospital.security;

import com.hospital.entity.Role;

public class AuthSession {

    private final Long userId;
    private final Role role;
    private final String name;
    private final String email;

    public AuthSession(Long userId, Role role, String name, String email) {
        this.userId = userId;
        this.role = role;
        this.name = name;
        this.email = email;
    }

    public Long getUserId() {
        return userId;
    }

    public Role getRole() {
        return role;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }
}
