package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.PracticeOption;

import java.sql.*;
import java.util.HashSet;
import java.util.Set;

public class StudentCardProgressDAO {
    // Load the IDs of study and practice cards completed by the student.
    public Set<Long> findCompletedCardIds(long studentId) throws SQLException {
        Set<Long> completed = new HashSet<>();
        String sql = "SELECT card_id FROM student_card_progress WHERE student_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next())
                    completed.add(rs.getLong("card_id"));
            }
        }
        return completed;
    }

    // Mark the card completed without replacing its original completion time.
    public void completeCard(long studentId, long cardId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            completeCard(connection, studentId, cardId);
        }
    }

    // Mark the card completed without replacing its original completion time.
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

    // Save the selected option and completed-card progress together.
    public void savePracticeAttempt(long studentId, PracticeOption option) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                savePracticeAttempt(connection, studentId, option);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    // The caller owns the transaction so batch progress and the attempt commit together.
    public long savePracticeAttempt(Connection connection, long studentId, PracticeOption option) throws SQLException {
        String sql = """
                INSERT INTO practice_attempts (student_id, practice_card_id, selected_option_id, is_correct)
                SELECT ?, practice_card_id, id, is_correct FROM practice_options
                WHERE id=? AND practice_card_id=? AND is_correct=?
                """;
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, studentId);
            stmt.setLong(2, option.getId());
            stmt.setLong(3, option.getPracticeCardId());
            stmt.setBoolean(4, option.isCorrect());
            if (stmt.executeUpdate() != 1)
                throw new SQLException("Practice option is no longer available.");
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next())
                    throw new SQLException("Missing practice attempt ID.");
                long id = keys.getLong(1);
                completeCard(connection, studentId, option.getPracticeCardId());
                return id;
            }
        }
    }
}
