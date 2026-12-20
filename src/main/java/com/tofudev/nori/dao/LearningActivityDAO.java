package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.LearningActivity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class LearningActivityDAO {
    public LearningActivity findById(long id) throws SQLException {
        String sql = "SELECT * FROM activities WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<LearningActivity> findBySectionId(long id) throws SQLException {
        String sql = "SELECT * FROM activities WHERE section_id = ? ORDER BY sort_order";
        List<LearningActivity> results = new ArrayList<>();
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

    private LearningActivity map(ResultSet rs) throws SQLException {
        return new LearningActivity(rs.getLong("id"), rs.getLong("section_id"), rs.getString("activity_type"), rs.getString("title"), rs.getString("description"), rs.getInt("estimated_minutes"), rs.getInt("sort_order"), rs.getBoolean("is_required"));
    }
}
