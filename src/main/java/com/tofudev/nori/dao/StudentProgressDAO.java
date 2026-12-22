package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class StudentProgressDAO {
    public record SectionCounts(int studyDone, int studyTotal, int practiceDone, int practiceTotal, int requiredDone,
            int requiredTotal, BigDecimal requiredMinutes, BigDecimal completedMinutes) {
        public static final SectionCounts EMPTY = new SectionCounts(0, 0, 0, 0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO);

        // Return the number of completed items.
        public int done() {
            return studyDone + practiceDone;
        }

        // Return the total number of items.
        public int total() {
            return studyTotal + practiceTotal;
        }

        // Determine whether all required work is complete.
        public boolean complete() {
            return total() > 0 && done() == total();
        }

        // Combine the two progress-count summaries.
        public SectionCounts plus(SectionCounts other) {
            return new SectionCounts(studyDone + other.studyDone, studyTotal + other.studyTotal,
                    practiceDone + other.practiceDone, practiceTotal + other.practiceTotal,
                    requiredDone + other.requiredDone, requiredTotal + other.requiredTotal,
                    requiredMinutes.add(other.requiredMinutes), completedMinutes.add(other.completedMinutes));
        }
    }

    public record Accuracy(int firstTotal, int firstCorrect, int attempts, int correct) {
    }

    public record Event(LocalDateTime time, String kind, String lesson, String title, String result) {
    }

    // Unique card completion is the only source of earned card/workload progress.
    public Map<Long, SectionCounts> sections(long studentId) throws SQLException {
        String sql = """
                SELECT s.id,
                  SUM(CASE WHEN a.activity_type='STUDY' AND p.card_id IS NOT NULL THEN 1 ELSE 0 END) study_done,
                  SUM(CASE WHEN a.activity_type='STUDY' AND k.id IS NOT NULL THEN 1 ELSE 0 END) study_total,
                  SUM(CASE WHEN a.activity_type='PRACTICE' AND p.card_id IS NOT NULL THEN 1 ELSE 0 END) practice_done,
                  SUM(CASE WHEN a.activity_type IN ('STUDY','PRACTICE') AND s.is_required AND a.is_required AND k.is_required
                    AND p.card_id IS NOT NULL THEN 1 ELSE 0 END) required_done,
                  SUM(CASE WHEN a.activity_type='PRACTICE' AND k.id IS NOT NULL THEN 1 ELSE 0 END) practice_total,
                  SUM(CASE WHEN a.activity_type IN ('STUDY','PRACTICE') AND s.is_required AND a.is_required AND k.is_required THEN 1 ELSE 0 END) required_total,
                  SUM(CASE WHEN a.activity_type IN ('STUDY','PRACTICE') AND s.is_required AND a.is_required AND k.is_required
                    THEN k.estimated_minutes ELSE 0 END) required_minutes,
                  SUM(CASE WHEN a.activity_type IN ('STUDY','PRACTICE') AND s.is_required AND a.is_required AND k.is_required
                    AND p.card_id IS NOT NULL THEN k.estimated_minutes ELSE 0 END) completed_minutes
                FROM sections s JOIN lessons l ON l.id=s.lesson_id JOIN courses c ON c.id=l.course_id
                LEFT JOIN activities a ON a.section_id=s.id AND a.activity_type IN ('STUDY','PRACTICE')
                LEFT JOIN cards k ON k.activity_id=a.id
                LEFT JOIN student_card_progress p ON p.card_id=k.id AND p.student_id=?
                WHERE l.published=TRUE AND c.selectable=TRUE AND s.section_type<>'ASSESSMENT'
                GROUP BY s.id
                """;
        Map<Long, SectionCounts> result = new HashMap<>();
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            try (var rs = stmt.executeQuery()) {
                while (rs.next())
                    result.put(rs.getLong("id"),
                            new SectionCounts(rs.getInt("study_done"), rs.getInt("study_total"),
                                    rs.getInt("practice_done"), rs.getInt("practice_total"), rs.getInt("required_done"),
                                    rs.getInt("required_total"), rs.getBigDecimal("required_minutes"),
                                    rs.getBigDecimal("completed_minutes")));
            }
        }
        return result;
    }

    // Calculate the student’s practice accuracy from saved attempts.
    public Accuracy accuracy(long studentId, long courseId) throws SQLException {
        String sql = """
                SELECT COUNT(*) attempts,COALESCE(SUM(CASE WHEN t.is_correct THEN 1 ELSE 0 END),0) correct,
                    COALESCE(SUM(CASE WHEN t.id=(SELECT MIN(f.id) FROM practice_attempts f
                        WHERE f.student_id=t.student_id AND f.practice_card_id=t.practice_card_id) THEN 1 ELSE 0 END),0) first_total,
                    COALESCE(SUM(CASE WHEN t.is_correct AND t.id=(SELECT MIN(f.id) FROM practice_attempts f
                        WHERE f.student_id=t.student_id AND f.practice_card_id=t.practice_card_id) THEN 1 ELSE 0 END),0) first_correct
                FROM practice_attempts t JOIN cards k ON k.id=t.practice_card_id
                JOIN activities a ON a.id=k.activity_id JOIN sections s ON s.id=a.section_id
                JOIN lessons l ON l.id=s.lesson_id JOIN courses c ON c.id=l.course_id
                WHERE t.student_id=? AND l.course_id=? AND l.published AND c.selectable AND a.activity_type='PRACTICE'
                """;
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            stmt.setLong(2, courseId);
            try (var rs = stmt.executeQuery()) {
                rs.next();
                return new Accuracy(rs.getInt("first_total"), rs.getInt("first_correct"), rs.getInt("attempts"),
                        rs.getInt("correct"));
            }
        }
    }

    // History counts actual saved events, not an estimated study timer.
    public List<Event> recent(long studentId, long courseId) throws SQLException {
        String sql = """
                SELECT occurred_at,kind,lesson,title,result FROM (
                    SELECT p.completed_at occurred_at,'Study' kind,l.title lesson,k.title title,'Completed' result,k.id ref
                    FROM student_card_progress p JOIN cards k ON k.id=p.card_id
                    JOIN activities a ON a.id=k.activity_id JOIN sections s ON s.id=a.section_id
                    JOIN lessons l ON l.id=s.lesson_id WHERE p.student_id=? AND l.course_id=? AND a.activity_type='STUDY'
                    UNION ALL
                    SELECT t.attempted_at,'Practice',l.title,k.title,CASE WHEN t.is_correct THEN 'Correct' ELSE 'Incorrect' END,t.id
                    FROM practice_attempts t JOIN cards k ON k.id=t.practice_card_id
                    JOIN activities a ON a.id=k.activity_id JOIN sections s ON s.id=a.section_id
                    JOIN lessons l ON l.id=s.lesson_id WHERE t.student_id=? AND l.course_id=?
                    UNION ALL
                    SELECT f.submitted_at,'Assessment',l.title,'Lesson assessment',
                         CONCAT(f.score,' / 15',CASE WHEN f.score>=12 THEN ' · Passed' ELSE ' · Not passed' END),f.id
                    FROM fundamentals_attempts f JOIN lessons l ON l.id=f.lesson_id
                    WHERE f.student_id=? AND l.course_id=? AND f.score IS NOT NULL AND f.submitted_at IS NOT NULL
                ) events ORDER BY occurred_at DESC,kind,ref DESC LIMIT 30
                """;
        List<Event> result = new ArrayList<>();
        try (var db = DatabaseConnection.getConnection(); var stmt = db.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i += 2) {
                stmt.setLong(i, studentId);
                stmt.setLong(i + 1, courseId);
            }
            try (var rs = stmt.executeQuery()) {
                while (rs.next())
                    result.add(new Event(rs.getObject(1, LocalDateTime.class), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getString(5)));
            }
        }
        return result;
    }
}
