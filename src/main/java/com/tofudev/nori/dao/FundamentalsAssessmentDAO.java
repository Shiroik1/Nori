package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.util.SessionManager;
import java.sql.*;
import java.util.*;

public class FundamentalsAssessmentDAO {
    public record Question(int number, String prompt, List<String> choices) {}
    public record Status(int best, boolean unfinished) {}
    public static final int SIZE = 15;
    public static final int PASS = 12;

    private long student() {
        if (!SessionManager.hasRole(UserRole.STUDENT)) throw new IllegalStateException("Sign in as a student.");
        return SessionManager.getCurrentUser().getId();
    }

    public Status status(long lesson) throws SQLException {
        String sql = """
                SELECT COALESCE(MAX(score),-1), COUNT(*)-COUNT(score)
                FROM fundamentals_attempts WHERE student_id=? AND lesson_id=?
                """;
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, student());
            stmt.setLong(2, lesson);
            try (var rs = stmt.executeQuery()) {
                rs.next();
                return new Status(rs.getInt(1), rs.getInt(2) > 0);
            }
        }
    }

    public long startOrResume(long lesson) throws SQLException {
        long owner = student();
        try (var db = DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                long id = openAttempt(db, owner, lesson);
                if (id == 0) {
                    id = createAttempt(db, owner, lesson);
                    snapshot(db, id, lesson);
                }
                db.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                db.rollback();
                throw e;
            }
        }
    }

    private long openAttempt(Connection db, long owner, long lesson) throws SQLException {
        String sql = """
                SELECT f.id FROM lessons l JOIN courses c ON l.course_id=c.id
                LEFT JOIN fundamentals_attempts f ON f.lesson_id=l.id AND f.student_id=? AND f.score IS NULL
                WHERE l.id=? AND l.published=TRUE AND c.code='FUNDAMENTALS'
                AND NOT EXISTS (
                  SELECT 1 FROM sections s JOIN activities a ON a.section_id=s.id
                  JOIN cards k ON k.activity_id=a.id
                  LEFT JOIN student_card_progress p ON p.student_id=? AND p.card_id=k.id
                  WHERE s.lesson_id=l.id AND s.is_required AND a.is_required AND k.is_required
                  AND a.activity_type IN ('STUDY','PRACTICE') AND p.card_id IS NULL)
                """;
        try (var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, owner);
            stmt.setLong(2, lesson);
            stmt.setLong(3, owner);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Finish the lesson cards first.");
                return rs.getLong(1);
            }
        }
    }

    private long createAttempt(Connection db, long owner, long lesson) throws SQLException {
        String sql = "INSERT INTO fundamentals_attempts(student_id,lesson_id) VALUES(?,?)";
        try (var stmt = db.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, owner);
            stmt.setLong(2, lesson);
            stmt.executeUpdate();
            try (var rs = stmt.getGeneratedKeys()) {
                if (!rs.next()) throw new SQLException("Missing attempt ID.");
                return rs.getLong(1);
            }
        }
    }

    private void snapshot(Connection db, long id, long lesson) throws SQLException {
        String bank = """
                SELECT q.card_id,q.question_text FROM practice_questions q
                JOIN cards k ON k.id=q.card_id JOIN activities a ON a.id=k.activity_id
                JOIN sections s ON s.id=a.section_id WHERE s.lesson_id=? AND a.activity_type='PRACTICE'
                ORDER BY RAND() LIMIT 15
                """;
        String insert = """
                INSERT INTO fundamentals_answers(attempt_id,position_no,prompt,option_a,option_b,option_c,option_d,correct_no)
                VALUES(?,?,?,?,?,?,?,?)
                """;
        try (var questions = db.prepareStatement(bank);
             var options = db.prepareStatement("SELECT option_text,is_correct FROM practice_options WHERE practice_card_id=? ORDER BY RAND()");
             var save = db.prepareStatement(insert)) {
            questions.setLong(1, lesson);
            int number = 0;
            try (var rs = questions.executeQuery()) {
                while (rs.next()) {
                    save.setLong(1, id);
                    save.setInt(2, ++number);
                    save.setString(3, rs.getString(2));
                    options.setLong(1, rs.getLong(1));
                    int count = 0, correct = 0;
                    try (var choices = options.executeQuery()) {
                        while (choices.next()) {
                            save.setString(4 + count++, choices.getString(1));
                            if (choices.getBoolean(2)) {
                                if (correct != 0) throw new SQLException("Ambiguous question.");
                                correct = count;
                            }
                        }
                    }
                    if (count != 4 || correct == 0) throw new SQLException("Invalid question.");
                    save.setInt(8, correct);
                    save.addBatch();
                }
            }
            if (number != SIZE) throw new SQLException("The lesson needs 15 questions.");
            save.executeBatch();
        }
    }

    public Question next(long id) throws SQLException {
        String sql = """
                SELECT position_no,prompt,option_a,option_b,option_c,option_d
                FROM fundamentals_answers q JOIN fundamentals_attempts f ON f.id=q.attempt_id
                WHERE f.id=? AND f.student_id=? AND f.score IS NULL AND selected_no IS NULL
                ORDER BY position_no LIMIT 1
                """;
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, id);
            stmt.setLong(2, student());
            try (var rs = stmt.executeQuery()) {
                if (!rs.next()) return null;
                return new Question(rs.getInt(1), rs.getString(2),
                        List.of(rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6)));
            }
        }
    }

    public void answer(long id, int number, int choice) throws SQLException {
        String sql = """
                UPDATE fundamentals_answers SET selected_no=? WHERE attempt_id=? AND position_no=?
                AND selected_no IS NULL AND EXISTS (SELECT 1 FROM fundamentals_attempts
                WHERE id=? AND student_id=? AND score IS NULL)
                """;
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setInt(1, choice);
            stmt.setLong(2, id);
            stmt.setInt(3, number);
            stmt.setLong(4, id);
            stmt.setLong(5, student());
            if (stmt.executeUpdate() != 1) throw new SQLException("Reopen the attempt to continue.");
        }
    }

    public int finish(long id) throws SQLException {
        String sql = """
                UPDATE fundamentals_attempts SET score=(SELECT SUM(selected_no=correct_no)
                FROM fundamentals_answers WHERE attempt_id=?), submitted_at=CURRENT_TIMESTAMP
                WHERE id=? AND student_id=? AND score IS NULL AND
                (SELECT COUNT(selected_no) FROM fundamentals_answers WHERE attempt_id=?)=15
                """;
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql);
             var result = db.prepareStatement("SELECT score FROM fundamentals_attempts WHERE id=? AND student_id=? AND score IS NOT NULL")) {
            stmt.setLong(1, id);
            stmt.setLong(2, id);
            stmt.setLong(3, student());
            stmt.setLong(4, id);
            stmt.executeUpdate();
            result.setLong(1, id);
            result.setLong(2, student());
            try (var rs = result.executeQuery()) {
                if (!rs.next()) throw new SQLException("Assessment incomplete.");
                return rs.getInt(1);
            }
        }
    }
}
