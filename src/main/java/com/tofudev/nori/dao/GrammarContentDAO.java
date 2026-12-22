package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.GrammarContent;
import java.sql.SQLException;

public class GrammarContentDAO {
    // Load grammar content matching the supplied card ID.
    public GrammarContent findByCardId(long cardId) throws SQLException {
        String sql = "SELECT * FROM grammar_content WHERE card_id = ?";
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, cardId);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next())
                    return null;
                return new GrammarContent(cardId, rs.getString("pattern_text"), rs.getString("meaning"),
                        rs.getString("formation"), rs.getString("explanation"));
            }
        }
    }
}
