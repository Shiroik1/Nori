package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class SectionProgressDAO {
    public record Counts(int done, int total) {
        public boolean complete() { return total > 0 && done == total; }
    }

    public Map<Long, Counts> findForStudent(long studentId) throws SQLException {
        String sql = """
                SELECT a.section_id, COUNT(p.card_id) done, COUNT(c.id) total
                FROM activities a JOIN cards c ON c.activity_id=a.id
                LEFT JOIN student_card_progress p ON p.card_id=c.id AND p.student_id=?
                WHERE a.activity_type IN ('STUDY','PRACTICE')
                GROUP BY a.section_id
                """;
        Map<Long, Counts> results = new HashMap<>();
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            try (var rs = stmt.executeQuery()) {
                while (rs.next()) results.put(rs.getLong("section_id"), new Counts(rs.getInt("done"), rs.getInt("total")));
            }
        }
        return results;
    }
}
