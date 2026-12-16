package com.voteconnect.voteconnect;

import jakarta.persistence.*;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fullName;

    @Column(unique = true, nullable = false)
    private String email;

    private String mobile;

    private String password;

    private String role;

    public User() {
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public List<String> getRoles() {
        if (role == null || role.isBlank()) {
            return List.of();
        }

        return Arrays.stream(role.split(","))
                .map(String::trim)
                .map(String::toUpperCase)
                .filter(r -> !r.isEmpty())
                .distinct()
                .toList();
    }

    public boolean hasRole(String requiredRole) {
        return requiredRole != null
                && getRoles().contains(requiredRole.trim().toUpperCase());
    }

    public void setRoles(List<String> roles) {
        if (roles == null || roles.isEmpty()) {
            this.role = "";
            return;
        }

        this.role = roles.stream()
                .filter(r -> r != null && !r.isBlank())
                .map(String::trim)
                .map(String::toUpperCase)
                .distinct()
                .collect(Collectors.joining(","));
    }
}