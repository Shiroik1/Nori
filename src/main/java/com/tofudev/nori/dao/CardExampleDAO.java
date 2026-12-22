package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.CardExample;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CardExampleDAO {
    // Load card example records matching the supplied card ID.
    public List<CardExample> findByCardId(long cardId) throws SQLException {
        List<CardExample> examples = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection();
                var stmt = db.prepareStatement("SELECT * FROM card_examples WHERE card_id=? ORDER BY sort_order")) {
            stmt.setLong(1, cardId);
            try (var rs = stmt.executeQuery()) {
                while (rs.next()) {
                    examples.add(new CardExample(rs.getLong("id"), cardId, rs.getString("japanese_text"),
                            rs.getString("reading"), rs.getString("english_text"), rs.getInt("sort_order")));
                }
            }
        }
        return examples;
    }
}
