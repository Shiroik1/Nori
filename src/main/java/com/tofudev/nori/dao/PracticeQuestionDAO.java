package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.PracticeQuestion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class PracticeQuestionDAO {
    public PracticeQuestion findByCardId(long id) throws SQLException {
        String sql = "SELECT * FROM practice_questions WHERE card_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private PracticeQuestion map(ResultSet rs) throws SQLException {
        return new PracticeQuestion(rs.getLong("card_id"), rs.getLong("target_learning_card_id"), rs.getString("question_text"), rs.getString("explanation"));
    }
}
