package com.hospital.dto;

import com.hospital.entity.Role;

public class AuthResponseDto {

    private String token;
    private Long userId;
    private Role role;
    private String name;
    private String email;

    public AuthResponseDto() {
    }

    public AuthResponseDto(String token, Long userId, Role role, String name, String email) {
        this.token = token;
        this.userId = userId;
        this.role = role;
        this.name = name;
        this.email = email;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
