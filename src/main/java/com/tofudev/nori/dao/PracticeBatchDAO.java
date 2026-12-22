package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.*;
import java.sql.*;
import java.util.*;

public class PracticeBatchDAO {
    public static final int BATCH_SIZE = 10;

    public record Candidate(long cardId, String sectionType, String lesson, String section, Boolean latestCorrect,
            Boolean firstCorrect) {
    }

    public record Batch(long id, PracticeMode mode) {
    }

    public record Item(int position, long cardId, String sectionType, Long selectedId, Boolean correct) {
    }

    // Only questions linked to a published, already studied learning card are eligible.
    public List<Candidate> candidates(long studentId) throws SQLException {
        String sql = """
                SELECT q.card_id,s.section_type,l.title lesson,s.title section,
                       last_attempt.is_correct latest_correct,first_attempt.is_correct first_correct
                FROM practice_questions q
                JOIN cards k ON k.id=q.card_id JOIN activities a ON a.id=k.activity_id
                JOIN sections s ON s.id=a.section_id JOIN lessons l ON l.id=s.lesson_id
                JOIN cards source_card ON source_card.id=q.target_learning_card_id
                JOIN activities source_activity ON source_activity.id=source_card.activity_id
                JOIN student_card_progress p ON p.card_id=source_card.id AND p.student_id=?
                LEFT JOIN practice_attempts last_attempt ON last_attempt.id=(
                    SELECT MAX(t.id) FROM practice_attempts t WHERE t.student_id=p.student_id AND t.practice_card_id=q.card_id)
                LEFT JOIN practice_attempts first_attempt ON first_attempt.id=(
                    SELECT MIN(t.id) FROM practice_attempts t WHERE t.student_id=p.student_id AND t.practice_card_id=q.card_id)
                WHERE l.published=TRUE AND a.activity_type='PRACTICE'
                AND source_activity.activity_type='STUDY' AND source_activity.section_id=s.id
                AND s.section_type IN ('KANA','VOCABULARY','GRAMMAR','GRAMMER','KANJI','READING','LISTENING')
                ORDER BY l.lesson_number,s.sort_order,a.sort_order,k.sort_order
                """;
        List<Candidate> result = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            try (var rs = stmt.executeQuery()) {
                while (rs.next())
                    result.add(new Candidate(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getObject(5, Boolean.class), rs.getObject(6, Boolean.class)));
            }
        }
        return result;
    }

    // Find the student's existing unfinished practice batch.
    public Batch open(long studentId) throws SQLException {
        try (var db = DatabaseConnection.getConnection()) {
            return open(db, studentId);
        }
    }

    // Find the student's existing unfinished practice batch.
    private Batch open(Connection db, long studentId) throws SQLException {
        try (var stmt = db
                .prepareStatement("SELECT id,mode FROM practice_batches WHERE student_id=? AND finished_at IS NULL")) {
            stmt.setLong(1, studentId);
            try (var rs = stmt.executeQuery()) {
                return rs.next() ? new Batch(rs.getLong(1), PracticeMode.valueOf(rs.getString(2))) : null;
            }
        }
    }

    // Save a batch and its ordered questions so it can be resumed.
    public Batch create(long studentId, PracticeMode mode, List<Long> ids) throws SQLException {
        if (ids.isEmpty() || ids.size() > BATCH_SIZE || new HashSet<>(ids).size() != ids.size())
            throw new IllegalArgumentException("Invalid practice batch.");
        try (var db = DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                Batch existing = open(db, studentId);
                if (existing != null) {
                    db.commit();
                    return existing;
                }
                long id;
                try (var stmt = db.prepareStatement("INSERT INTO practice_batches(student_id,mode) VALUES(?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    stmt.setLong(1, studentId);
                    stmt.setString(2, mode.name());
                    stmt.executeUpdate();
                    try (var rs = stmt.getGeneratedKeys()) {
                        if (!rs.next())
                            throw new SQLException("Missing batch ID.");
                        id = rs.getLong(1);
                    }
                }
                try (var stmt = db.prepareStatement(
                        "INSERT INTO practice_batch_items(batch_id,position_no,practice_card_id) VALUES(?,?,?)")) {
                    for (int i = 0; i < ids.size(); i++) {
                        stmt.setLong(1, id);
                        stmt.setInt(2, i + 1);
                        stmt.setLong(3, ids.get(i));
                        stmt.addBatch();
                    }
                    stmt.executeBatch();
                }
                db.commit();
                return new Batch(id, mode);
            } catch (SQLException e) {
                db.rollback();
                throw e;
            }
        }
    }

    // Load a saved batch's questions and recorded answers.
    public List<Item> items(long studentId, long batchId) throws SQLException {
        String sql = """
                SELECT i.position_no,i.practice_card_id,s.section_type,t.selected_option_id,t.is_correct
                FROM practice_batch_items i JOIN practice_batches b ON b.id=i.batch_id
                JOIN cards k ON k.id=i.practice_card_id JOIN activities a ON a.id=k.activity_id
                JOIN sections s ON s.id=a.section_id JOIN lessons l ON l.id=s.lesson_id
                LEFT JOIN practice_attempts t ON t.id=i.attempt_id
                WHERE b.student_id=? AND b.id=? AND l.published=TRUE
                ORDER BY i.position_no
                """;
        List<Item> result = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            stmt.setLong(2, batchId);
            try (var rs = stmt.executeQuery()) {
                while (rs.next())
                    result.add(new Item(rs.getInt(1), rs.getLong(2), rs.getString(3), rs.getObject(4, Long.class),
                            rs.getObject(5, Boolean.class)));
            }
        }
        return result;
    }

    // Save a practice answer and batch position together in one transaction.
    public void answer(long studentId, long batchId, int position, PracticeOption option) throws SQLException {
        String lock = """
                SELECT i.attempt_id,i.practice_card_id,t.selected_option_id,t.is_correct FROM practice_batch_items i
                JOIN practice_batches b ON b.id=i.batch_id LEFT JOIN practice_attempts t ON t.id=i.attempt_id
                JOIN cards k ON k.id=i.practice_card_id JOIN activities a ON a.id=k.activity_id
                JOIN sections s ON s.id=a.section_id JOIN lessons l ON l.id=s.lesson_id
                WHERE b.student_id=? AND b.id=? AND i.position_no=? AND b.finished_at IS NULL
                AND l.published=TRUE FOR UPDATE
                """;
        try (var db = DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                try (var stmt = db.prepareStatement(lock)) {
                    stmt.setLong(1, studentId);
                    stmt.setLong(2, batchId);
                    stmt.setInt(3, position);
                    try (var rs = stmt.executeQuery()) {
                        if (!rs.next() || rs.getLong(2) != option.getPracticeCardId())
                            throw new SQLException("Practice batch has changed.");
                        if (rs.getObject(1) != null) {
                            if (rs.getLong(3) != option.getId() || rs.getBoolean(4) != option.isCorrect())
                                throw new SQLException("This answer was already saved.");
                            db.commit();
                            return;
                        }
                    }
                }
                long attempt = new StudentCardProgressDAO().savePracticeAttempt(db, studentId, option);
                try (var stmt = db.prepareStatement(
                        "UPDATE practice_batch_items SET attempt_id=? WHERE batch_id=? AND position_no=? AND attempt_id IS NULL")) {
                    stmt.setLong(1, attempt);
                    stmt.setLong(2, batchId);
                    stmt.setInt(3, position);
                    if (stmt.executeUpdate() != 1)
                        throw new SQLException("Answer was already saved.");
                }
                db.commit();
            } catch (SQLException e) {
                db.rollback();
                throw e;
            }
        }
    }

    // Count questions in a batch owned by the student.
    public int itemCount(long studentId, long batchId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM practice_batch_items i JOIN practice_batches b ON b.id=i.batch_id WHERE b.student_id=? AND b.id=?";
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            stmt.setLong(2, batchId);
            try (var rs = stmt.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // End a batch without deleting any already recorded answer or course progress.
    public void endEarly(long studentId, long batchId) throws SQLException {
        try (var db = DatabaseConnection.getConnection();
                var stmt = db.prepareStatement(
                        "UPDATE practice_batches SET finished_at=CURRENT_TIMESTAMP WHERE student_id=? AND id=? AND finished_at IS NULL")) {
            stmt.setLong(1, studentId);
            stmt.setLong(2, batchId);
            stmt.executeUpdate();
        }
    }

    // Close the batch after all questions have been answered.
    public void finish(long studentId, long batchId) throws SQLException {
        String sql = """
                UPDATE practice_batches SET finished_at=CURRENT_TIMESTAMP
                WHERE student_id=? AND id=? AND finished_at IS NULL
                AND NOT EXISTS (SELECT 1 FROM practice_batch_items WHERE batch_id=? AND attempt_id IS NULL)
                """;
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            stmt.setLong(2, batchId);
            stmt.setLong(3, batchId);
            stmt.executeUpdate();
        }
    }
}
