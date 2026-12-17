package com.tofudev.nori.service;

import com.tofudev.nori.dao.UserDAO;
import com.tofudev.nori.util.PasswordUtil;
import com.tofudev.nori.util.ValidationUtil;

import java.sql.SQLException;

public class AuthService {
    private final UserDAO userDAO = new UserDAO();

    public boolean register(
            String displayName,
            String username,
            String password,
            String confirmPassword
    ) throws SQLException{
        username = ValidationUtil.normalizeUsername(username);

        ValidationUtil.isValidDisplayName(displayName);
        ValidationUtil.isValidUsername(username);
        ValidationUtil.isValidPassword(password);

        if(!password.equals(confirmPassword)){
            throw new IllegalArgumentException("Passwords do not match.");
        }

        if(userDAO.usernameExists(username)){
            throw new IllegalArgumentException("Username is already taken.");
        }

        String passwordHash = PasswordUtil.hashPassword(password);

        return userDAO.createStudent(username,displayName.trim(),passwordHash);

    }
}
