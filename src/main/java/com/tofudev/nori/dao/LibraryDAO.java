package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class LibraryDAO {
    public record Entry(long cardId, String title, String course, String lesson, String section, String type,
            String searchText, LocalDateTime completedAt) {
    }

    private static final String QUERY = """
            SELECT k.id,k.title,c.title course,l.title lesson,s.title section,s.section_type,
                   CONCAT_WS(' ',kc.character_text,kc.reading,kc.example_word,kc.example_meaning,
                     v.word,v.reading,v.meaning,g.pattern_text,g.meaning,j.character_text,j.meanings) search_text,
                   p.completed_at
            FROM student_card_progress p JOIN cards k ON k.id=p.card_id
            JOIN activities a ON a.id=k.activity_id JOIN sections s ON s.id=a.section_id
            JOIN lessons l ON l.id=s.lesson_id JOIN courses c ON c.id=l.course_id
            LEFT JOIN kana_content kc ON kc.card_id=k.id
            LEFT JOIN vocabulary_content v ON v.card_id=k.id
            LEFT JOIN grammar_content g ON g.card_id=k.id
            LEFT JOIN kanji_content j ON j.card_id=k.id
            WHERE p.student_id=? AND a.activity_type='STUDY' AND l.published=TRUE
            AND c.selectable=TRUE AND s.section_type IN ('KANA','VOCABULARY','GRAMMER','GRAMMAR','KANJI','READING','LISTENING')
            """;

    // Load previously studied content belonging to the student.
    public List<Entry> findStudied(long studentId) throws SQLException {
        return query(studentId, null);
    }

    // Load previously studied content belonging to the student.
    public Entry findStudiedCard(long studentId, long cardId) throws SQLException {
        List<Entry> rows = query(studentId, cardId);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    // Execute the parameterized library query and map its results.
    private List<Entry> query(long studentId, Long cardId) throws SQLException {
        String sql = QUERY + (cardId == null ? " ORDER BY p.completed_at DESC,k.id DESC" : " AND k.id=?");
        List<Entry> entries = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            if (cardId != null)
                stmt.setLong(2, cardId);
            try (var rs = stmt.executeQuery()) {
                while (rs.next())
                    entries.add(new Entry(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getString(5), rs.getString(6), rs.getString(7), rs.getObject(8, LocalDateTime.class)));
            }
        }
        return entries;
    }
}
