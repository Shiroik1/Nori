package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.Section;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SectionDAO {
    // Load section matching the supplied id.
    public Section findById(long id) throws SQLException {
        String sql = "SELECT * FROM sections WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    // Load section records matching the supplied lesson ID.
    public List<Section> findByLessonId(long id) throws SQLException {
        String sql = "SELECT * FROM sections WHERE lesson_id = ? ORDER BY sort_order";
        List<Section> results = new ArrayList<>();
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

    // Convert the current database row into its model object.
    private Section map(ResultSet rs) throws SQLException {
        return new Section(rs.getLong("id"), rs.getLong("lesson_id"), rs.getString("section_type"),
                rs.getString("title"), rs.getInt("sort_order"), rs.getBoolean("is_required"));
    }
}
