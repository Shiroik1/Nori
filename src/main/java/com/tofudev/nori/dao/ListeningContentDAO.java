package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.ListeningContent;
import java.sql.SQLException;

public class ListeningContentDAO {
    // Load listening content records matching the supplied card ID.
    public ListeningContent findByCardId(long cardId) throws SQLException {
        String sql = "SELECT * FROM listening_content WHERE card_id = ?";
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, cardId);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next())
                    return null;
                return new ListeningContent(cardId, rs.getString("audio_path"), rs.getString("transcript"),
                        rs.getString("translation"));
            }
        }
    }
}
