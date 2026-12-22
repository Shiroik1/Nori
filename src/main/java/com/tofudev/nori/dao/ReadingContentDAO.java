package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.ReadingContent;
import java.sql.SQLException;

public class ReadingContentDAO {
    // Load reading content matching the supplied card ID.
    public ReadingContent findByCardId(long cardId) throws SQLException {
        String sql = "SELECT * FROM reading_content WHERE card_id = ?";
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, cardId);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next())
                    return null;
                return new ReadingContent(cardId, rs.getString("passage"), rs.getString("reading_support"),
                        rs.getString("translation"));
            }
        }
    }
}
