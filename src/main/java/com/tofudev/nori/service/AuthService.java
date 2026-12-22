package com.tofudev.nori.service;

import com.tofudev.nori.dao.UserDAO;
import com.tofudev.nori.model.User;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.util.PasswordUtil;
import com.tofudev.nori.util.ValidationUtil;

import java.sql.SQLException;

public class AuthService {
    private final UserDAO userDAO = new UserDAO();

    // Validate account details, hash the password and create the student account.
    public boolean register(String displayName, String username, String password, String confirmPassword)
            throws SQLException {
        username = ValidationUtil.normalizeUsername(username);

        ValidationUtil.isValidDisplayName(displayName);
        ValidationUtil.isValidUsername(username);
        ValidationUtil.isValidPassword(password);

        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }

        if (userDAO.usernameExists(username)) {
            throw new IllegalArgumentException("Username is already taken.");
        }

        String passwordHash = PasswordUtil.hashPassword(password);

        return userDAO.createStudent(username, displayName.trim(), passwordHash);

    }

    // Verify the credentials, account availability and requested role.
    public User login(String username, String password, UserRole expectedRole) throws SQLException {
        if (username == null || username.isBlank()) {
            return null;
        }
        if (password == null || password.isBlank()) {
            return null;
        }

        username = ValidationUtil.normalizeUsername(username);

        User user = userDAO.findByUsername(username);

        if (user == null) {
            return null;
        }

        if (!user.isActive()) {
            return null;
        }

        if (user.getRole() != expectedRole) {
            return null;
        }

        boolean passwordMatches = PasswordUtil.verifyPassword(password, user.getPasswordHash());
        if (!passwordMatches) {
            return null;
        }

        return user;

    }
}
