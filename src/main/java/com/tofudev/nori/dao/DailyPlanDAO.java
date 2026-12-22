package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class DailyPlanDAO {
    public record CardInfo(long id, long lessonId, long sectionId, String type, String title, BigDecimal minutes,
            boolean required, boolean done, Long sourceId, boolean sourceDone, LocalDate lastAttempt, Boolean correct) {
    }

    public record Task(String type, long lessonId, Long cardId, LocalDate origin, BigDecimal minutes, String reason) {
        // Return the identifier used to group or deduplicate this task.
        public String key() {
            return type + ":" + (cardId == null ? lessonId : cardId);
        }
    }

    public record Entry(Task task, Long sectionId, String lesson, String section, String title, boolean done,
            boolean available) {
    }

    public record Plan(long id, int goal, List<Entry> entries) {
    }

    // Load learning and practice cards with their completion and review history.
    public List<CardInfo> cards(long student, long course) throws SQLException {
        String sql = """
                SELECT k.id,l.id,s.id,a.activity_type,k.title,k.estimated_minutes,
                    s.is_required AND a.is_required AND k.is_required,p.card_id IS NOT NULL,
                    q.target_learning_card_id,source.card_id IS NOT NULL,DATE(t.attempted_at),t.is_correct
                FROM cards k JOIN activities a ON a.id=k.activity_id JOIN sections s ON s.id=a.section_id
                JOIN lessons l ON l.id=s.lesson_id JOIN courses c ON c.id=l.course_id
                LEFT JOIN student_card_progress p ON p.card_id=k.id AND p.student_id=?
                LEFT JOIN practice_questions q ON q.card_id=k.id
                LEFT JOIN student_card_progress source ON source.card_id=q.target_learning_card_id AND source.student_id=?
                LEFT JOIN practice_attempts t ON t.id=(SELECT MAX(x.id) FROM practice_attempts x
                    WHERE x.student_id=? AND x.practice_card_id=k.id)
                WHERE l.course_id=? AND l.published AND c.selectable AND s.section_type<>'ASSESSMENT'
                    AND a.activity_type IN ('STUDY','PRACTICE')
                ORDER BY l.lesson_number,s.sort_order,CASE WHEN a.activity_type='STUDY' THEN 0 ELSE 1 END,a.sort_order,k.sort_order
                """;
        List<CardInfo> result = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection(); var ps = db.prepareStatement(sql)) {
            for (int i = 1; i <= 3; i++)
                ps.setLong(i, student);
            ps.setLong(4, course);
            try (var r = ps.executeQuery()) {
                while (r.next())
                    result.add(new CardInfo(r.getLong(1), r.getLong(2), r.getLong(3), r.getString(4), r.getString(5),
                            r.getBigDecimal(6), r.getBoolean(7), r.getBoolean(8), r.getObject(9, Long.class),
                            r.getBoolean(10), r.getObject(11, LocalDate.class), r.getObject(12, Boolean.class)));
            }
        }
        return result;
    }

    private static final String ENTRIES = """
            SELECT t.task_type,t.lesson_id,t.card_id,t.origin_date,t.estimated_minutes,t.reason,s.id,l.title,s.title,
              COALESCE(k.title,'Lesson assessment'),
              CASE WHEN t.task_type='ASSESSMENT' THEN EXISTS(SELECT 1 FROM fundamentals_attempts f
                   WHERE f.student_id=p.student_id AND f.lesson_id=t.lesson_id AND f.submitted_at IS NOT NULL
                     AND (f.score>=12 OR f.submitted_at>=t.origin_date))
                   WHEN t.task_type='REVIEW' THEN EXISTS(SELECT 1 FROM practice_attempts x
                   WHERE x.student_id=p.student_id AND x.practice_card_id=t.card_id AND x.attempted_at>=t.origin_date)
                   ELSE EXISTS(SELECT 1 FROM student_card_progress x WHERE x.student_id=p.student_id AND x.card_id=t.card_id)
              END done,
              l.published AND c.selectable AND l.course_id=p.course_id AND
                  (t.task_type='ASSESSMENT' OR (s.lesson_id=l.id AND a.activity_type=CASE WHEN t.task_type='REVIEW' THEN 'PRACTICE' ELSE t.task_type END)) available
            FROM daily_study_tasks t JOIN daily_study_plans p ON p.id=t.plan_id
            JOIN lessons l ON l.id=t.lesson_id JOIN courses c ON c.id=l.course_id
            LEFT JOIN cards k ON k.id=t.card_id LEFT JOIN activities a ON a.id=k.activity_id LEFT JOIN sections s ON s.id=a.section_id
            """;

    // Read saved daily tasks with current availability and completion status.
    private List<Entry> entries(Connection db, String filter, long student, long course, LocalDate date)
            throws SQLException {
        List<Entry> result = new ArrayList<>();
        try (var ps = db.prepareStatement(ENTRIES + filter)) {
            ps.setLong(1, student);
            ps.setLong(2, course);
            ps.setObject(3, date);
            try (var r = ps.executeQuery()) {
                while (r.next())
                    result.add(new Entry(
                            new Task(r.getString(1), r.getLong(2), r.getObject(3, Long.class),
                                    r.getObject(4, LocalDate.class), r.getBigDecimal(5), r.getString(6)),
                            r.getObject(7, Long.class), r.getString(8), r.getString(9), r.getString(10),
                            r.getBoolean(11), r.getBoolean(12)));
            }
        }
        return result;
    }

    // Load earlier plan tasks for carryover scheduling.
    public List<Entry> previous(long student, long course, LocalDate date) throws SQLException {
        try (var db = DatabaseConnection.getConnection()) {
            return entries(db,
                    " WHERE p.student_id=? AND p.course_id=? AND p.plan_date<? ORDER BY p.plan_date,t.position_no",
                    student, course, date);
        }
    }

    // Insert saved flashcard tasks into the plan's original order.
    private void mergeFlashcards(Connection db, List<Entry> entries, long plan, long student, LocalDate date)
            throws SQLException {
        String sql = """
                SELECT t.position_no,f.id,t.estimated_minutes,f.archived,
                       EXISTS(SELECT 1 FROM flashcard_reviews r WHERE r.flashcard_id=f.id AND r.reviewed_at>=?)
                FROM daily_flashcard_tasks t JOIN flashcards f ON f.id=t.flashcard_id
                WHERE t.plan_id=? AND f.student_id=? ORDER BY t.position_no
                """;
        try (var ps = db.prepareStatement(sql)) {
            ps.setObject(1, date);
            ps.setLong(2, plan);
            ps.setLong(3, student);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    var task = new Task("FLASHCARD", 0, rs.getLong(2), date, rs.getBigDecimal(3), "DUE");
                    entries.add(Math.min(entries.size(), rs.getInt(1) - 1), new Entry(task, null, "Personal flashcards",
                            null, "Flashcard", rs.getBoolean(5), !rs.getBoolean(4)));
                }
            }
        }
    }

    // Find a saved plan for a student, course and date.
    private Plan find(Connection db, long student, long course, LocalDate date) throws SQLException {
        try (var ps = db.prepareStatement(
                "SELECT id,goal_minutes FROM daily_study_plans WHERE student_id=? AND course_id=? AND plan_date=?")) {
            ps.setLong(1, student);
            ps.setLong(2, course);
            ps.setObject(3, date);
            try (var r = ps.executeQuery()) {
                if (!r.next())
                    return null;
                long id = r.getLong(1);
                int goal = r.getInt(2);
                var items = entries(db,
                        " WHERE p.student_id=? AND p.course_id=? AND p.plan_date=? ORDER BY t.position_no", student,
                        course, date);
                mergeFlashcards(db, items, id, student, date);
                return new Plan(id, goal, items);
            }
        }
    }

    // Find a saved plan for a student, course and date.
    public Plan find(long student, long course, LocalDate date) throws SQLException {
        try (var db = DatabaseConnection.getConnection()) {
            return find(db, student, course, date);
        }
    }

    // Persist a new daily plan and its ordered tasks in one transaction.
    public Plan create(long student, long course, LocalDate date, int goal, List<Task> tasks) throws SQLException {
        try (var db = DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                // Same account lock used by assessment starts; prevents duplicate plans across LAN clients.
                try (var lock = db.prepareStatement("SELECT id FROM accounts WHERE id=? FOR UPDATE")) {
                    lock.setLong(1, student);
                    try (var r = lock.executeQuery()) {
                        if (!r.next())
                            throw new SQLException("Account unavailable.");
                    }
                }
                Plan existing = find(db, student, course, date);
                if (existing != null) {
                    db.commit();
                    return existing;
                }
                long id;
                try (var ps = db.prepareStatement(
                        "INSERT INTO daily_study_plans(student_id,course_id,plan_date,goal_minutes) VALUES(?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, student);
                    ps.setLong(2, course);
                    ps.setObject(3, date);
                    ps.setInt(4, goal);
                    ps.executeUpdate();
                    try (var r = ps.getGeneratedKeys()) {
                        if (!r.next())
                            throw new SQLException("Missing plan ID.");
                        id = r.getLong(1);
                    }
                }
                try (var ps = db.prepareStatement(
                        "INSERT INTO daily_study_tasks(plan_id,position_no,task_type,lesson_id,card_id,origin_date,estimated_minutes,reason) VALUES(?,?,?,?,?,?,?,?)");
                        var flash = db.prepareStatement(
                                "INSERT INTO daily_flashcard_tasks(plan_id,position_no,flashcard_id,estimated_minutes) VALUES(?,?,?,?)")) {
                    int position = 0;
                    for (Task task : tasks) {
                        position++;
                        if (task.type().equals("FLASHCARD")) {
                            flash.setLong(1, id);
                            flash.setInt(2, position);
                            flash.setLong(3, task.cardId());
                            flash.setBigDecimal(4, task.minutes());
                            flash.addBatch();
                            continue;
                        }
                        ps.setLong(1, id);
                        ps.setInt(2, position);
                        ps.setString(3, task.type());
                        ps.setLong(4, task.lessonId());
                        ps.setObject(5, task.cardId());
                        ps.setObject(6, task.origin());
                        ps.setBigDecimal(7, task.minutes());
                        ps.setString(8, task.reason());
                        ps.addBatch();
                    }
                    if (tasks.stream().anyMatch(t -> !t.type().equals("FLASHCARD")))
                        ps.executeBatch();
                    if (tasks.stream().anyMatch(t -> t.type().equals("FLASHCARD")))
                        flash.executeBatch();
                }
                db.commit();
            } catch (SQLException | RuntimeException e) {
                db.rollback();
                throw e;
            }
        }
        return find(student, course, date);
    }

    // Save the student's daily study goal.
    public void updateGoal(long student, int goal) throws SQLException {
        try (var db = DatabaseConnection.getConnection();
                var ps = db.prepareStatement("UPDATE student_profiles SET daily_goal_minutes=? WHERE student_id=?")) {
            ps.setInt(1, goal);
            ps.setLong(2, student);
            ps.executeUpdate();
        }
    }
}
