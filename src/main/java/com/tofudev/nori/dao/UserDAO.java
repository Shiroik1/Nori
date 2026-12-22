package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.User;
import com.tofudev.nori.model.UserRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {
    // Insert the new student account with its password hash.
    public boolean createStudent(String username, String displayName, String passwordHash) throws SQLException {
        String sql = """
                INSERT INTO accounts
                (username,display_name,password_hash)
                VALUES(?,?,?);
                """;
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, displayName);
            stmt.setString(3, passwordHash);

            return stmt.executeUpdate() == 1;
        }
    }

    // Load user matching the supplied username.
    public User findByUsername(String username) throws SQLException {
        String sql = """
                SELECT * FROM accounts WHERE username=?;
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet result = stmt.executeQuery()) {
                if (result.next()) {
                    return mapUser(result);
                }
                return null;
            }
        }
    }

    // Load user matching the supplied id.
    public User findById(long id) throws SQLException {
        String sql = """
                SELECT * FROM accounts WHERE id=?;
                """;
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet result = stmt.executeQuery()) {
                if (result.next()) {
                    return mapUser(result);
                }
                return null;
            }
        }
    }

    // Check whether the normalized username is already registered.
    public boolean usernameExists(String username) throws SQLException {
        String sql = """
                SELECT 1 FROM accounts WHERE username=?;
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet result = stmt.executeQuery()) {
                return result.next();
            }
        }
    }

    // Load all available rows of the requested entity.
    public List<User> findAll() throws SQLException {
        String sql = """
                SELECT * FROM accounts ORDER BY id ASC;
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            List<User> users = new ArrayList<>();
            try (ResultSet result = stmt.executeQuery()) {
                while (result.next()) {
                    users.add(mapUser(result));
                }
            }
            return users;
        }
    }

    // Save the account’s new display name.
    public boolean updateDisplayName(long id, String name) throws SQLException {
        String sql = """
                UPDATE accounts SET display_name=? WHERE id=?;
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, name);
            stmt.setLong(2, id);

            return stmt.executeUpdate() == 1;
        }
    }

    // Update whether the account can sign in.
    public boolean setActive(long id, boolean active) throws SQLException {
        String sql = """
                UPDATE accounts SET active=? WHERE id=?;
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setBoolean(1, active);
            stmt.setLong(2, id);

            return stmt.executeUpdate() == 1;
        }
    }

    // Convert the current database row into an account model.
    private User mapUser(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String username = rs.getString("username");
        String displayName = rs.getString("display_name");
        String passwordHash = rs.getString("password_hash");
        UserRole role = UserRole.valueOf(rs.getString("role"));
        boolean is_admin = rs.getBoolean("is_system_admin");
        boolean active = rs.getBoolean("active");
        LocalDateTime created_at = rs.getObject("created_at", LocalDateTime.class);

        return new User(id, username, displayName, passwordHash, role, is_admin, active, created_at);
    }
}
