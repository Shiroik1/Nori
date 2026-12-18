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
    public List<Course> findAll() throws SQLException {
        String sql = """
                SELECT * FROM courses ORDER BY id ASC;
                """;

        try(Connection connection = DatabaseConnection.getConnection();
            PreparedStatement stmt = connection.prepareStatement(sql)){
            List<Course> courses = new ArrayList<>();
            try(ResultSet result = stmt.executeQuery()){
                while(result.next()){
                    courses.add(mapCourse(result));
                }
            }
            return courses;
        }
    }

    public List<Course> findSelectableCourses() throws SQLException {
        String sql = """
                SELECT * FROM courses WHERE selectable = TRUE ORDER BY id;
                """;

        try(Connection connection = DatabaseConnection.getConnection();
        PreparedStatement stmt = connection.prepareStatement(sql)){
            List<Course> courses = new ArrayList<>();
            try(ResultSet result = stmt.executeQuery()){
                while(result.next()){
                    courses.add(mapCourse(result));
                }
            }
            return courses;
        }
    }

    public Course findById(long id) throws SQLException{
        String sql = """
                SELECT * FROM courses WHERE id=?;
                """;

        try(Connection connection = DatabaseConnection.getConnection();
        PreparedStatement stmt = connection.prepareStatement(sql)){
            stmt.setLong(1, id);
            try(ResultSet result = stmt.executeQuery()){
                if (result.next()){
                    return mapCourse(result);
                }
                return null;
            }
        }
    }

    public Course findByCode(String code) throws SQLException{
        String sql = """
                SELECT * FROM courses WHERE code=?
                """;

        try(Connection connection = DatabaseConnection.getConnection();
        PreparedStatement stmt = connection.prepareStatement(sql)){
            stmt.setString(1, code);
            try(ResultSet result = stmt.executeQuery()){
                if (result.next()){
                    return mapCourse(result);
                }
                return null;
            }
        }
    }

    public Course mapCourse(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String code = rs.getString("code");
        String title = rs.getString("title");
        boolean selectable = rs.getBoolean("selectable");

        return new Course(id,code,title,selectable);
    }
}
