package com.tofudev.nori.util;

import java.util.Locale;
import java.util.Set;

public class ValidationUtil {
    private static final Set<String> COMMON_PASSWORDS = Set.of("123456789012345", "passwordpassword", "123456789123456",
            "qwertyuiopasdfgh");

    private static final int MAX_DISPLAY_NAME_LENGTH = 100;

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 128;

    // Check whether the display name satisfies the input rules.
    public static boolean isValidDisplayName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Display name must not be empty or blank.");
        }
        if (name.trim().length() > MAX_DISPLAY_NAME_LENGTH) {
            throw new IllegalArgumentException("Display name must be under 100 characters.");
        }
        return true;
    }

    // Check whether the username satisfies the input rules.
    public static boolean isValidUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username must not be empty or blank.");
        }
        return normalizeUsername(username).matches("[a-zA-Z0-9_]{3,32}");
    }

    // Check whether the password satisfies the input rules.
    public static boolean isValidPassword(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password must not be empty or blank.");
        }
        if (password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password should be between 8-128 characters.");
        }
        if (COMMON_PASSWORDS.contains(password.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Please think of a stronger password.");
        }
        return true;
    }

    // Normalize the username before matching or saving it.
    public static String normalizeUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username must not be null.");
        }
        return username.trim().toLowerCase(Locale.ROOT);
    }

}
