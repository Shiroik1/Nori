package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.Lesson;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class LessonDAO {
    // Load lesson matching the supplied id.
    public Lesson findById(long id) throws SQLException {
        String sql = "SELECT * FROM lessons WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    // Load lesson records matching the supplied course ID.
    public List<Lesson> findByCourseId(long id) throws SQLException {
        String sql = "SELECT * FROM lessons WHERE course_id = ? ORDER BY lesson_number";
        List<Lesson> results = new ArrayList<>();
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
    private Lesson map(ResultSet rs) throws SQLException {
        return new Lesson(rs.getLong("id"), rs.getLong("course_id"), rs.getInt("lesson_number"), rs.getString("title"),
                rs.getString("description"), rs.getBoolean("published"));
    }
}
