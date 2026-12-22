package com.tofudev.nori.util;

import com.tofudev.nori.model.User;
import com.tofudev.nori.model.UserRole;

public final class SessionManager {
    private static User currentUser;

    // Prevent direct construction of this utility class.
    private SessionManager() {

    }

    // Store a valid active account as the signed-in user.
    public static void startSession(User user) {
        if (user == null || !user.isActive()) {
            throw new IllegalArgumentException("Invalid user session.");
        }
        currentUser = user;
    }

    // Return the account associated with the current session.
    public static User getCurrentUser() {
        return currentUser;
    }

    // Check whether an account is signed in.
    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    // Check whether the active session has the requested role.
    public static boolean hasRole(UserRole role) {
        return isLoggedIn() && currentUser.isActive() && currentUser.getRole() == role;
    }

    // Clear the signed-in account.
    public static void endSession() {
        currentUser = null;
    }
}
