package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.Course;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CourseDAO {
    // Load all available rows of the requested entity.
    public List<Course> findAll() throws SQLException {
        String sql = """
                SELECT * FROM courses ORDER BY id ASC;
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            List<Course> courses = new ArrayList<>();
            try (ResultSet result = stmt.executeQuery()) {
                while (result.next()) {
                    courses.add(mapCourse(result));
                }
            }
            return courses;
        }
    }

    // Load only courses that allow enrollment.
    public List<Course> findSelectableCourses() throws SQLException {
        String sql = """
                SELECT * FROM courses WHERE selectable = TRUE ORDER BY id;
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            List<Course> courses = new ArrayList<>();
            try (ResultSet result = stmt.executeQuery()) {
                while (result.next()) {
                    courses.add(mapCourse(result));
                }
            }
            return courses;
        }
    }

    // Load course matching the supplied id.
    public Course findById(long id) throws SQLException {
        String sql = """
                SELECT * FROM courses WHERE id=?;
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet result = stmt.executeQuery()) {
                if (result.next()) {
                    return mapCourse(result);
                }
                return null;
            }
        }
    }

    // Load course matching the supplied code.
    public Course findByCode(String code) throws SQLException {
        String sql = """
                SELECT * FROM courses WHERE code=?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, code);
            try (ResultSet result = stmt.executeQuery()) {
                if (result.next()) {
                    return mapCourse(result);
                }
                return null;
            }
        }
    }

    // Convert the current database row into a course.
    public Course mapCourse(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String code = rs.getString("code");
        String title = rs.getString("title");
        boolean selectable = rs.getBoolean("selectable");

        return new Course(id, code, title, selectable);
    }
}
