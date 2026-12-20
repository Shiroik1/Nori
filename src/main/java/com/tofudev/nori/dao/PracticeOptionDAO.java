package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.PracticeOption;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PracticeOptionDAO {
    public PracticeOption findById(long id) throws SQLException {
        String sql = "SELECT * FROM practice_options WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<PracticeOption> findByPracticeCardId(long id) throws SQLException {
        String sql = "SELECT * FROM practice_options WHERE practice_card_id = ? ORDER BY id";
        List<PracticeOption> results = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    results.add(map(rs));
                }
            }
        }
        return results;
    }

    private PracticeOption map(ResultSet rs) throws SQLException {
        return new PracticeOption(rs.getLong("id"), rs.getLong("practice_card_id"), rs.getString("option_text"), rs.getBoolean("is_correct"));
    }
}
