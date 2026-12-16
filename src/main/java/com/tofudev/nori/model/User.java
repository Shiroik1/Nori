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

    public User(long id, String username, String displayName, String passwordHash, UserRole role, boolean systemAdmin, boolean active, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.systemAdmin = systemAdmin;
        this.active = active;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public UserRole getRole() {
        return role;
    }

    public boolean isSystemAdmin() {
        return systemAdmin;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
