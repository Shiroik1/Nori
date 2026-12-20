package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.PracticeOption;

import java.sql.*;
import java.util.HashSet;
import java.util.Set;

public class StudentCardProgressDAO {
    public Set<Long> findCompletedCardIds(long studentId) throws SQLException {
        Set<Long> completed = new HashSet<>();
        String sql = "SELECT card_id FROM student_card_progress WHERE student_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) completed.add(rs.getLong("card_id"));
            }
        }
        return completed;
    }

    public void completeCard(long studentId, long cardId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            completeCard(connection, studentId, cardId);
        }
    }

    private void completeCard(Connection connection, long studentId, long cardId) throws SQLException {
        String sql = """
                INSERT INTO student_card_progress (student_id, card_id)
                VALUES (?, ?) ON DUPLICATE KEY UPDATE completed_at = completed_at
                """;
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            stmt.setLong(2, cardId);
            stmt.executeUpdate();
        }
    }

    public void savePracticeAttempt(long studentId, PracticeOption option) throws SQLException {
        String sql = """
                INSERT INTO practice_attempts (student_id, practice_card_id, selected_option_id, is_correct)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setLong(1, studentId);
                stmt.setLong(2, option.getPracticeCardId());
                stmt.setLong(3, option.getId());
                stmt.setBoolean(4, option.isCorrect());
                stmt.executeUpdate();
                completeCard(connection, studentId, option.getPracticeCardId());
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }
}
