package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.KanjiContent;
import java.sql.SQLException;

public class KanjiContentDAO {
    public KanjiContent findByCardId(long cardId) throws SQLException {
        String sql = "SELECT * FROM kanji_content WHERE card_id = ?";
        try (var db = DatabaseConnection.getConnection();
             var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, cardId);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next()) return null;
                int strokes = rs.getInt("stroke_count");
                Integer strokeCount = rs.wasNull() ? null : strokes;
                return new KanjiContent(cardId, rs.getString("character_text"),
                        rs.getString("meanings"),
                        rs.getString("onyomi"),
                        rs.getString("kunyomi"),
                        strokeCount);
            }
        }
    }
}
