package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.KanaContent;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class KanaContentDAO {
    public KanaContent findByCardId(long id) throws SQLException {
        String sql = "SELECT * FROM kana_content WHERE card_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private KanaContent map(ResultSet rs) throws SQLException {
        return new KanaContent(rs.getLong("card_id"), rs.getString("character_text"), rs.getString("reading"), rs.getString("example_word"), rs.getString("example_meaning"), rs.getString("audio_path"));
    }
}
