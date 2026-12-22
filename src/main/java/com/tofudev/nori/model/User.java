package com.tofudev.nori.model;

import java.time.LocalDateTime;

public class User {
    private long id;
    private String username;
    private String displayName;
    private String passwordHash;
    private UserRole role;
    private boolean systemAdmin;
    private boolean active;
    private LocalDateTime createdAt;

    // Initialize user with the supplied values.
    public User(long id, String username, String displayName, String passwordHash, UserRole role, boolean systemAdmin,
            boolean active, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.systemAdmin = systemAdmin;
        this.active = active;
        this.createdAt = createdAt;
    }

    // Return the id.
    public long getId() {
        return id;
    }

    // Return the username.
    public String getUsername() {
        return username;
    }

    // Return the display name.
    public String getDisplayName() {
        return displayName;
    }

    // Return the password hash.
    public String getPasswordHash() {
        return passwordHash;
    }

    // Return the role.
    public UserRole getRole() {
        return role;
    }

    // Check whether system admin is true.
    public boolean isSystemAdmin() {
        return systemAdmin;
    }

    // Check whether active is true.
    public boolean isActive() {
        return active;
    }

    // Return the created at.
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
