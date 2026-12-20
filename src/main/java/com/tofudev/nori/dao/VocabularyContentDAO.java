package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.VocabularyContent;
import java.sql.SQLException;

public class VocabularyContentDAO {
    public VocabularyContent findByCardId(long cardId) throws SQLException {
        String sql = "SELECT * FROM vocabulary_content WHERE card_id = ?";
        try (var db = DatabaseConnection.getConnection();
             var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, cardId);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next()) return null;
                return new VocabularyContent(cardId, rs.getString("word"),
                        rs.getString("reading"),
                        rs.getString("meaning"),
                        rs.getString("part_of_speech"),
                        rs.getString("audio_path"));
            }
        }
    }
}
