package com.tofudev.nori.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {
    // Prevent direct construction of this utility class.
    private DatabaseConnection() {
    }

    // Read a nonblank environment setting or use its default.
    private static String setting(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value.strip();
    }

    // Classroom clients can point to a shared host without editing or rebuilding Nori.
    public static String endpoint() throws SQLException {
        String host = setting("NORI_DB_HOST", "localhost");
        String port = setting("NORI_DB_PORT", "3306");
        if (!host.matches("[a-zA-Z0-9][a-zA-Z0-9.-]{0,252}") || host.contains(".."))
            throw new SQLException("Use a hostname or IPv4 address for NORI_DB_HOST.");
        if (!port.matches("[0-9]{1,5}") || Integer.parseInt(port) < 1 || Integer.parseInt(port) > 65535)
            throw new SQLException("NORI_DB_PORT must be between 1 and 65535.");
        return host + ":" + port + "/nori";
    }

    // Open a JDBC connection using the configured account and connection timeouts.
    public static Connection getConnection() throws SQLException {
        String password = System.getenv("NORI_DB_PASSWORD");
        if (password == null || password.isBlank())
            throw new SQLException("NORI_DB_PASSWORD environment variable is not set.");
        var settings = new Properties();
        settings.setProperty("user", setting("NORI_DB_USER", "nori_app"));
        settings.setProperty("password", password);
        settings.setProperty("connectTimeout", "5000");
        settings.setProperty("socketTimeout", "30000");
        return DriverManager.getConnection("jdbc:mysql://" + endpoint(), settings);
    }
}
