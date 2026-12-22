package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.Flashcard;
import java.sql.*;
import java.time.*;
import java.util.*;

public class FlashcardDAO {
    // Only the 46 basic characters of each script. Special sounds belong to lesson 3.
    public void ensureKanaDecks(long student, LocalDate today) throws SQLException {
        String sql = """
                INSERT INTO flashcards(student_id,deck,front_text,back_text,notes,due_date,builtin_card_id)
                SELECT ?,CASE WHEN l.lesson_number=1 THEN 'Hiragana' ELSE 'Katakana' END,
                       kc.character_text,CONCAT_WS(CHAR(10),kc.reading,kc.example_word,kc.example_meaning),'',?,k.id
                FROM courses c JOIN lessons l ON l.course_id=c.id JOIN sections s ON s.lesson_id=l.id
                JOIN activities a ON a.section_id=s.id JOIN cards k ON k.activity_id=a.id
                JOIN kana_content kc ON kc.card_id=k.id
                LEFT JOIN flashcards f ON f.student_id=? AND f.builtin_card_id=k.id
                WHERE c.code='FUNDAMENTALS' AND l.lesson_number IN (1,2) AND l.published AND c.selectable
                  AND s.section_type='KANA' AND a.activity_type='STUDY' AND f.id IS NULL
                ORDER BY l.lesson_number,s.sort_order,a.sort_order,k.sort_order
                ON DUPLICATE KEY UPDATE builtin_card_id=VALUES(builtin_card_id)
                """;
        try (var db = DatabaseConnection.getConnection(); var ps = db.prepareStatement(sql)) {
            ps.setLong(1, student);
            ps.setObject(2, today);
            ps.setLong(3, student);
            ps.executeUpdate();
        }
    }

    // Load the student's flashcards, including their review schedule.
    public List<Flashcard> list(long student) throws SQLException {
        String sql = """
                SELECT f.id, f.deck, f.front_text, f.back_text, f.notes, f.due_date,
                       f.interval_days, f.last_rating, f.revision,
                       (SELECT COUNT(*) FROM flashcard_reviews r WHERE r.flashcard_id=f.id), f.builtin_card_id IS NOT NULL
                FROM flashcards f WHERE f.student_id=? AND f.archived=FALSE
                ORDER BY f.due_date, CASE WHEN f.last_rating IN ('AGAIN','HARD') THEN 0 ELSE 1 END, f.id
                """;
        List<Flashcard> result = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection(); var ps = db.prepareStatement(sql)) {
            ps.setLong(1, student);
            try (var rs = ps.executeQuery()) {
                while (rs.next())
                    result.add(new Flashcard(rs.getLong(1), student, rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getString(5), rs.getObject(6, LocalDate.class), rs.getInt(7), rs.getString(8),
                            rs.getInt(9), rs.getInt(10), rs.getBoolean(11)));
            }
        }
        return result;
    }

    // Find unarchived flashcards due by the specified study date.
    public List<Long> dueIds(long student, LocalDate date) throws SQLException {
        String sql = """
                SELECT id FROM flashcards WHERE student_id=? AND archived=FALSE AND due_date<=? AND (builtin_card_id IS NULL OR last_rating IS NOT NULL)
                ORDER BY due_date, CASE WHEN last_rating IN ('AGAIN','HARD') THEN 0 ELSE 1 END, id
                """;
        List<Long> ids = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection(); var ps = db.prepareStatement(sql)) {
            ps.setLong(1, student);
            ps.setObject(2, date);
            try (var rs = ps.executeQuery()) {
                while (rs.next())
                    ids.add(rs.getLong(1));
            }
        }
        return ids;
    }

    // List deck names available for adding personal flashcards.
    public List<String> personalDecks(long student) throws SQLException {
        List<String> decks = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection();
                var ps = db.prepareStatement(
                        "SELECT DISTINCT deck FROM flashcards WHERE student_id=? AND archived=FALSE AND builtin_card_id IS NULL ORDER BY deck")) {
            ps.setLong(1, student);
            try (var rs = ps.executeQuery()) {
                while (rs.next())
                    decks.add(rs.getString(1));
            }
        }
        return decks;
    }

    // Insert a vocabulary flashcard into the selected personal deck.
    public boolean addWord(long student, String deck, String front, String back, LocalDate date) throws SQLException {
        try (var db = DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                try (var ps = db.prepareStatement("SELECT id FROM accounts WHERE id=? FOR UPDATE")) {
                    ps.setLong(1, student);
                    try (var rs = ps.executeQuery()) {
                        if (!rs.next())
                            throw new SQLException("Student unavailable.");
                    }
                }
                // Binary comparison preserves distinctions such as か vs が and あ vs ア.
                try (var ps = db.prepareStatement(
                        "SELECT id FROM flashcards WHERE student_id=? AND archived=FALSE AND builtin_card_id IS NULL AND deck=? AND CAST(front_text AS BINARY)=CAST(? AS BINARY) AND CAST(back_text AS BINARY)=CAST(? AS BINARY)")) {
                    ps.setLong(1, student);
                    ps.setString(2, deck);
                    ps.setString(3, front);
                    ps.setString(4, back);
                    try (var rs = ps.executeQuery()) {
                        if (rs.next()) {
                            db.commit();
                            return false;
                        }
                    }
                }
                try (var ps = db.prepareStatement(
                        "INSERT INTO flashcards(student_id,deck,front_text,back_text,notes,due_date) VALUES(?,?,?,?,'',?)")) {
                    ps.setLong(1, student);
                    ps.setString(2, deck);
                    ps.setString(3, front);
                    ps.setString(4, back);
                    ps.setObject(5, date);
                    ps.executeUpdate();
                }
                db.commit();
                return true;
            } catch (SQLException e) {
                db.rollback();
                throw e;
            }
        }
    }

    // Insert or update a flashcard with ownership checks.
    public void save(long student, Flashcard original, String deck, String front, String back, String notes,
            LocalDate today) throws SQLException {
        String sql = original == null
                ? "INSERT INTO flashcards(deck,front_text,back_text,notes,student_id,due_date) VALUES(?,?,?,?,?,?)"
                : "UPDATE flashcards SET deck=?,front_text=?,back_text=?,notes=?,revision=revision+1 WHERE student_id=? AND id=? AND revision=? AND archived=FALSE AND builtin_card_id IS NULL";
        try (var db = DatabaseConnection.getConnection(); var ps = db.prepareStatement(sql)) {
            ps.setString(1, deck);
            ps.setString(2, front);
            ps.setString(3, back);
            ps.setString(4, notes);
            ps.setLong(5, student);
            if (original == null)
                ps.setObject(6, today);
            else {
                ps.setLong(6, original.id());
                ps.setInt(7, original.revision());
            }
            check(ps.executeUpdate());
        }
    }

    // Set the archived state of a flashcard owned by the student.
    public void archive(long student, Flashcard card) throws SQLException {
        String sql = "UPDATE flashcards SET archived=TRUE,revision=revision+1 WHERE student_id=? AND id=? AND revision=? AND archived=FALSE AND builtin_card_id IS NULL";
        try (var db = DatabaseConnection.getConnection(); var ps = db.prepareStatement(sql)) {
            ps.setLong(1, student);
            ps.setLong(2, card.id());
            ps.setInt(3, card.revision());
            check(ps.executeUpdate());
        }
    }

    // Save a flashcard review and its next scheduled date atomically.
    public void rate(long student, Flashcard card, Flashcard.Rating rating, LocalDateTime now) throws SQLException {
        // Derive the next review date from the learner’s rating and prior interval.
        int days = rating.days(card.interval());
        LocalDate due = now.toLocalDate().plusDays(days);
        String sql = """
                UPDATE flashcards SET interval_days=?,due_date=?,last_rating=?,revision=revision+1
                WHERE student_id=? AND id=? AND revision=? AND archived=FALSE
                """;
        try (var db = DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                try (var ps = db.prepareStatement(sql)) {
                    ps.setInt(1, days);
                    ps.setObject(2, due);
                    ps.setString(3, rating.name());
                    ps.setLong(4, student);
                    ps.setLong(5, card.id());
                    ps.setInt(6, card.revision());
                    check(ps.executeUpdate());
                }
                try (var ps = db.prepareStatement(
                        "INSERT INTO flashcard_reviews(flashcard_id,rating,reviewed_at,next_due) VALUES(?,?,?,?)")) {
                    ps.setLong(1, card.id());
                    ps.setString(2, rating.name());
                    ps.setObject(3, now);
                    ps.setObject(4, due);
                    ps.executeUpdate();
                }
                db.commit();
            } catch (SQLException | RuntimeException e) {
                db.rollback();
                throw e;
            }
        }
    }

    // Confirm that the affected flashcard belongs to the student.
    private void check(int count) {
        if (count != 1)
            throw new IllegalStateException("This card has changed. Reopen Flashcards to refresh.");
    }
}
