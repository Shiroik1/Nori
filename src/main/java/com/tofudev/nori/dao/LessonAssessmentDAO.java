package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.util.SessionManager;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class LessonAssessmentDAO {
    public static final int SIZE = 15;
    public static final int PASS = 12;
    public static final int MIN_BANK = 30;

    public record Status(int best, int submitted, Long openAttempt, int bankSize, boolean requiredComplete,
            boolean published) {
        // Check whether the required criteria for starting an assessment are met.
        public boolean ready() {
            return published && requiredComplete && bankSize >= MIN_BANK;
        }

        // Determine whether the passing score has been reached.
        public boolean passed() {
            return best >= PASS;
        }

        // Check whether the student can start or resume an assessment.
        public boolean canStart() {
            return published && (openAttempt != null || ready());
        }
    }

    public record Attempt(long id, LocalDateTime started, LocalDateTime submitted, Integer score, int answered) {
    }

    public record Question(int number, String prompt, List<String> choices, String passage, String audioPath) {
    }

    public record Review(Question question, int selected, int correct, String explanation, String transcript,
            String translation) {
    }

    private record BankQuestion(long id, String prompt, List<String> choices, int correct, String explanation,
            String passage, String audioPath, String transcript, String translation) {
    }

    // Require an authenticated student and return their account ID.
    private long student() {
        if (!SessionManager.hasRole(UserRole.STUDENT))
            throw new IllegalStateException("Sign in as a student.");
        return SessionManager.getCurrentUser().getId();
    }

    // Read readiness, assessment history and required-card completion for a lesson.
    public Status status(long lesson) throws SQLException {
        try (var db = DatabaseConnection.getConnection()) {
            return status(db, student(), lesson);
        }
    }

    // Read lesson assessment status after checking teacher access to a student.
    public Status monitoredStatus(long studentId, long lesson) throws SQLException {
        new MonitoringDAO().requireStudent(studentId);
        try (var db = DatabaseConnection.getConnection()) {
            return status(db, studentId, lesson);
        }
    }

    // Read readiness, assessment history and required-card completion for a lesson.
    private Status status(Connection db, long student, long lesson) throws SQLException {
        String sql = """
                SELECT l.published AND c.selectable AS available,
                  EXISTS(SELECT 1 FROM sections s JOIN activities a ON a.section_id=s.id
                    JOIN cards k ON k.activity_id=a.id WHERE s.lesson_id=l.id AND s.section_type<>'ASSESSMENT'
                    AND a.activity_type IN ('STUDY','PRACTICE'))
                  AND NOT EXISTS(
                    SELECT 1 FROM sections s WHERE s.lesson_id=l.id AND s.is_required
                    AND s.section_type<>'ASSESSMENT' AND NOT EXISTS(
                        SELECT 1 FROM activities a JOIN cards k ON k.activity_id=a.id
                        WHERE a.section_id=s.id AND a.activity_type IN ('STUDY','PRACTICE')))
                  AND NOT EXISTS(
                    SELECT 1 FROM sections s JOIN activities a ON a.section_id=s.id
                    WHERE s.lesson_id=l.id AND s.section_type<>'ASSESSMENT' AND s.is_required AND a.is_required
                    AND a.activity_type IN ('STUDY','PRACTICE')
                    AND NOT EXISTS(SELECT 1 FROM cards k WHERE k.activity_id=a.id))
                  AND NOT EXISTS(
                    SELECT 1 FROM sections s JOIN activities a ON a.section_id=s.id
                    JOIN cards k ON k.activity_id=a.id
                    LEFT JOIN student_card_progress p ON p.student_id=? AND p.card_id=k.id
                    WHERE s.lesson_id=l.id AND s.section_type<>'ASSESSMENT' AND s.is_required
                    AND a.is_required AND k.is_required AND a.activity_type IN ('STUDY','PRACTICE')
                    AND p.card_id IS NULL) AS required_complete,
                  (SELECT COALESCE(MAX(f.score),-1) FROM fundamentals_attempts f WHERE f.student_id=? AND f.lesson_id=l.id) AS best,
                  (SELECT COUNT(f.score) FROM fundamentals_attempts f WHERE f.student_id=? AND f.lesson_id=l.id) AS submitted,
                  (SELECT f.id FROM fundamentals_attempts f WHERE f.student_id=? AND f.lesson_id=l.id AND f.score IS NULL) AS open_attempt
                FROM lessons l JOIN courses c ON c.id=l.course_id WHERE l.id=?
                """;
        int bankSize = loadBank(db, lesson).size();
        try (var stmt = db.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++)
                stmt.setLong(i, student);
            stmt.setLong(5, lesson);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next())
                    throw new IllegalArgumentException("Lesson not found.");
                return new Status(rs.getInt("best"), rs.getInt("submitted"), rs.getObject("open_attempt", Long.class),
                        bankSize, rs.getBoolean("required_complete"), rs.getBoolean("available"));
            }
        }
    }

    // Resume an unfinished attempt or create a randomized 15-question snapshot.
    public long startOrResume(long lesson) throws SQLException {
        long student = student();
        try (var db = DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                // Serialize starts for the same student. The existing unique open_slot is a second guard.
                try (var lock = db.prepareStatement(
                        "SELECT id FROM accounts WHERE id=? AND role='STUDENT' AND active=TRUE FOR UPDATE")) {
                    lock.setLong(1, student);
                    try (var rs = lock.executeQuery()) {
                        if (!rs.next())
                            throw new IllegalStateException("Student account unavailable.");
                    }
                }
                Status status = status(db, student, lesson);
                if (!status.published())
                    throw new IllegalStateException("This lesson is not available.");
                if (status.openAttempt() != null) {
                    db.commit();
                    return status.openAttempt();
                }
                if (!status.requiredComplete())
                    throw new IllegalStateException("Complete the required lesson cards first.");
                if (status.bankSize() < MIN_BANK)
                    throw new IllegalStateException("The lesson assessment needs at least 30 questions.");
                List<BankQuestion> bank = loadBank(db, lesson);
                if (bank.size() < MIN_BANK)
                    throw new IllegalStateException("The lesson assessment needs at least 30 valid questions.");
                // Select without replacement so each attempt contains distinct bank rows.
                Collections.shuffle(bank);
                long id = createAttempt(db, student, lesson);
                snapshot(db, id, bank.subList(0, SIZE));
                db.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                db.rollback();
                throw e;
            }
        }
    }

    // Count valid enabled questions available for a new assessment.
    int validCount(Connection db, long lesson) throws SQLException {
        return loadBank(db, lesson).size();
    }

    // Load enabled questions with four distinct choices and a valid answer key.
    private List<BankQuestion> loadBank(Connection db, long lesson) throws SQLException {
        List<BankQuestion> bank = new ArrayList<>();
        try (var stmt = db.prepareStatement(
                "SELECT * FROM lesson_assessment_bank WHERE lesson_id=? AND enabled=TRUE ORDER BY id")) {
            stmt.setLong(1, lesson);
            try (var rs = stmt.executeQuery()) {
                while (rs.next()) {
                    List<String> choices = List.of(rs.getString("option_a"), rs.getString("option_b"),
                            rs.getString("option_c"), rs.getString("option_d"));
                    int correct = rs.getInt("correct_no");
                    String prompt = rs.getString("prompt");
                    if (prompt.isBlank() || correct < 1 || correct > 4 || choices.stream().anyMatch(String::isBlank)
                            || choices.stream().map(String::strip).distinct().count() != 4)
                        continue;
                    bank.add(new BankQuestion(rs.getLong("id"), prompt, choices, correct, rs.getString("explanation"),
                            rs.getString("passage"), rs.getString("audio_path"), rs.getString("transcript"),
                            rs.getString("translation")));
                }
            }
        }
        return bank;
    }

    // Insert an assessment attempt and return its generated ID.
    private long createAttempt(Connection db, long student, long lesson) throws SQLException {
        try (var stmt = db.prepareStatement("INSERT INTO fundamentals_attempts(student_id,lesson_id) VALUES(?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, student);
            stmt.setLong(2, lesson);
            stmt.executeUpdate();
            try (var rs = stmt.getGeneratedKeys()) {
                if (!rs.next())
                    throw new SQLException("Missing attempt ID.");
                return rs.getLong(1);
            }
        }
    }

    // Save selected questions and shuffled choices with their adjusted answer keys.
    private void snapshot(Connection db, long id, List<BankQuestion> bank) throws SQLException {
        String answers = """
                INSERT INTO fundamentals_answers(attempt_id,position_no,prompt,option_a,option_b,option_c,option_d,correct_no)
                VALUES(?,?,?,?,?,?,?,?)
                """;
        String details = """
                INSERT INTO lesson_assessment_snapshot_details(attempt_id,position_no,bank_question_id,explanation,passage,audio_path,transcript,translation)
                VALUES(?,?,?,?,?,?,?,?)
                """;
        try (var save = db.prepareStatement(answers); var extra = db.prepareStatement(details)) {
            int number = 0;
            for (var q : bank) {
                List<Integer> order = new ArrayList<>(List.of(1, 2, 3, 4));
                // Shuffle choices and retain the original correct answer through its new index.
                Collections.shuffle(order);
                save.setLong(1, id);
                save.setInt(2, ++number);
                save.setString(3, q.prompt());
                for (int i = 0; i < 4; i++)
                    save.setString(i + 4, q.choices().get(order.get(i) - 1));
                save.setInt(8, order.indexOf(q.correct()) + 1);
                save.executeUpdate();
                extra.setLong(1, id);
                extra.setInt(2, number);
                extra.setLong(3, q.id());
                extra.setString(4, q.explanation());
                extra.setString(5, q.passage());
                extra.setString(6, q.audioPath());
                extra.setString(7, q.transcript());
                extra.setString(8, q.translation());
                extra.executeUpdate();
            }
        }
    }

    // List the student's assessment attempts for the selected lesson.
    public List<Attempt> history(long lesson) throws SQLException {
        String sql = """
                SELECT f.id,f.started_at,f.submitted_at,f.score,
                      (SELECT COUNT(selected_no) FROM fundamentals_answers q WHERE q.attempt_id=f.id) answered
                FROM fundamentals_attempts f WHERE student_id=? AND lesson_id=? ORDER BY f.id DESC
                """;
        List<Attempt> list = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, student());
            stmt.setLong(2, lesson);
            try (var rs = stmt.executeQuery()) {
                while (rs.next())
                    list.add(new Attempt(rs.getLong(1), rs.getObject(2, LocalDateTime.class),
                            rs.getObject(3, LocalDateTime.class), rs.getObject(4, Integer.class), rs.getInt(5)));
            }
        }
        return list;
    }

    // Load the first unanswered question from the saved attempt.
    public Question next(long id) throws SQLException {
        String sql = """
                SELECT q.position_no,q.prompt,q.option_a,q.option_b,q.option_c,q.option_d,d.passage,d.audio_path
                FROM fundamentals_answers q JOIN fundamentals_attempts f ON f.id=q.attempt_id
                LEFT JOIN lesson_assessment_snapshot_details d ON d.attempt_id=q.attempt_id AND d.position_no=q.position_no
                WHERE f.id=? AND f.student_id=? AND f.score IS NULL AND q.selected_no IS NULL
                ORDER BY q.position_no LIMIT 1
                """;
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, id);
            stmt.setLong(2, student());
            try (var rs = stmt.executeQuery()) {
                return rs.next() ? question(rs) : null;
            }
        }
    }

    // Convert a saved assessment row to the question shown to the student.
    private Question question(ResultSet rs) throws SQLException {
        return new Question(rs.getInt(1), rs.getString(2),
                List.of(rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6)), rs.getString(7),
                rs.getString(8));
    }

    // Lock an owned attempt and check whether it is already submitted.
    private Integer lockAttempt(Connection db, long id, long student) throws SQLException {
        try (var stmt = db
                .prepareStatement("SELECT score FROM fundamentals_attempts WHERE id=? AND student_id=? FOR UPDATE")) {
            stmt.setLong(1, id);
            stmt.setLong(2, student);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next())
                    throw new IllegalArgumentException("Assessment not found.");
                return rs.getObject(1, Integer.class);
            }
        }
    }

    // Validate the selected choice and save the answer to the current question.
    public void answer(long id, int number, int choice) throws SQLException {
        if (number < 1 || number > SIZE || choice < 1 || choice > 4)
            throw new IllegalArgumentException("Invalid answer.");
        long student = student();
        try (var db = DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                Integer score = lockAttempt(db, id, student);
                Integer previous;
                try (var stmt = db.prepareStatement(
                        "SELECT selected_no FROM fundamentals_answers WHERE attempt_id=? AND position_no=?")) {
                    stmt.setLong(1, id);
                    stmt.setInt(2, number);
                    try (var rs = stmt.executeQuery()) {
                        if (!rs.next())
                            throw new IllegalArgumentException("Question not found.");
                        previous = rs.getObject(1, Integer.class);
                    }
                }
                if (previous != null) {
                    if (previous != choice)
                        throw new IllegalStateException("This answer was already confirmed.");
                    db.commit();
                    return;
                }
                if (score != null)
                    throw new IllegalStateException("Assessment already submitted.");
                try (var stmt = db.prepareStatement(
                        "SELECT MIN(position_no) FROM fundamentals_answers WHERE attempt_id=? AND selected_no IS NULL")) {
                    stmt.setLong(1, id);
                    try (var rs = stmt.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) != number)
                            throw new IllegalStateException("Please resume from the first unanswered question.");
                    }
                }
                try (var stmt = db.prepareStatement(
                        "UPDATE fundamentals_answers SET selected_no=? WHERE attempt_id=? AND position_no=? AND selected_no IS NULL")) {
                    stmt.setInt(1, choice);
                    stmt.setLong(2, id);
                    stmt.setInt(3, number);
                    if (stmt.executeUpdate() != 1)
                        throw new SQLException("Answer changed. Reopen assessment.");
                }
                db.commit();
            } catch (SQLException | RuntimeException e) {
                db.rollback();
                throw e;
            }
        }
    }

    // Score a complete attempt and save its result exactly once.
    public int finish(long id) throws SQLException {
        long student = student();
        try (var db = DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                Integer existing = lockAttempt(db, id, student);
                if (existing != null) {
                    db.commit();
                    return existing;
                }
                int score;
                try (var stmt = db.prepareStatement("""
                        SELECT COUNT(*),COUNT(selected_no),SUM(CASE WHEN selected_no=correct_no THEN 1 ELSE 0 END)
                        FROM fundamentals_answers WHERE attempt_id=?
                        """)) {
                    stmt.setLong(1, id);
                    try (var rs = stmt.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) != SIZE || rs.getInt(2) != SIZE)
                            throw new IllegalStateException("Answer all 15 questions before submitting.");
                        score = rs.getInt(3);
                    }
                }
                try (var stmt = db.prepareStatement(
                        "UPDATE fundamentals_attempts SET score=?,submitted_at=CURRENT_TIMESTAMP WHERE id=? AND student_id=? AND score IS NULL")) {
                    stmt.setInt(1, score);
                    stmt.setLong(2, id);
                    stmt.setLong(3, student);
                    if (stmt.executeUpdate() != 1)
                        throw new SQLException("Unable to submit assessment.");
                }
                db.commit();
                return score;
            } catch (SQLException | RuntimeException e) {
                db.rollback();
                throw e;
            }
        }
    }

    // Load saved answers, correct choices and explanations after submission.
    public List<Review> review(long id) throws SQLException {
        String sql = """
                SELECT q.position_no,q.prompt,q.option_a,q.option_b,q.option_c,q.option_d,d.passage,d.audio_path,
                       q.selected_no,q.correct_no,d.explanation,d.transcript,d.translation
                FROM fundamentals_answers q JOIN fundamentals_attempts f ON f.id=q.attempt_id
                LEFT JOIN lesson_assessment_snapshot_details d ON d.attempt_id=q.attempt_id AND d.position_no=q.position_no
                WHERE f.id=? AND f.student_id=? AND f.score IS NOT NULL ORDER BY q.position_no
                """;
        List<Review> result = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, id);
            stmt.setLong(2, student());
            try (var rs = stmt.executeQuery()) {
                while (rs.next())
                    result.add(new Review(question(rs), rs.getInt(9), rs.getInt(10), rs.getString(11), rs.getString(12),
                            rs.getString(13)));
            }
        }
        if (result.isEmpty())
            throw new IllegalStateException("Results are only available after submission.");
        return result;
    }
}
