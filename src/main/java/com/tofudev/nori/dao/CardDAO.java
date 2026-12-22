package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.Card;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CardDAO {
    // Load card matching the supplied id.
    public Card findById(long id) throws SQLException {
        String sql = "SELECT * FROM cards WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    // Load card records matching the supplied activity ID.
    public List<Card> findByActivityId(long id) throws SQLException {
        String sql = "SELECT * FROM cards WHERE activity_id = ? ORDER BY sort_order";
        List<Card> results = new ArrayList<>();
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
    private Card map(ResultSet rs) throws SQLException {
        return new Card(rs.getLong("id"), rs.getLong("activity_id"), rs.getString("title"),
                rs.getBigDecimal("estimated_minutes"), rs.getInt("sort_order"), rs.getBoolean("is_required"));
    }
}
