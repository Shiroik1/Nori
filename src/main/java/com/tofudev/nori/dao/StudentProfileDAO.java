package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.sql.Types;

public class StudentProfileDAO {
    // Create the new record from the supplied values.
    public boolean create(long studentId) throws SQLException {
        String sql = """
                INSERT INTO student_profiles (student_id)
                VALUES (?);
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, studentId);

            return stmt.executeUpdate() == 1;
        }
    }

    // Load student profile matching the supplied student ID.
    public StudentProfile findByStudentId(long studentId) throws SQLException {
        String sql = """
                SELECT * FROM student_profiles WHERE student_id=?;
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            try (ResultSet result = stmt.executeQuery()) {
                if (result.next()) {
                    return mapProfile(result);
                }
                return null;
            }
        }
    }

    // Validate and persist the supplied data.
    public boolean save(StudentProfile profile) throws SQLException {

        String sql = """
                UPDATE student_profiles
                SET experience = ?,
                    kana_knowledge = ?,
                    learning_goal = ?,
                    available_minutes = ?,
                    daily_goal_minutes = ?,
                    has_exam_target = ?,
                    exam_level = ?,
                    exam_date = ?,
                    revision_weeks = ?,
                    recommended_course_id = ?,
                    selected_course_id = ?,
                    onboarding_mode = ?,
                    onboarding_step = ?,
                    onboarding_completed = ?
                WHERE student_id = ?;
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement stmt = connection.prepareStatement(sql)) {

            // Questionnaire answers
            stmt.setString(1, enumToString(profile.getExperience()));
            stmt.setString(2, enumToString(profile.getKanaKnowledge()));
            stmt.setString(3, enumToString(profile.getLearningGoal()));

            // Study time
            stmt.setObject(4, profile.getAvailableMinutes(), Types.INTEGER);
            stmt.setObject(5, profile.getDailyGoalMinutes(), Types.INTEGER);

            // Exam preferences
            stmt.setObject(6, profile.getHasExamTarget());
            stmt.setString(7, profile.getExamLevel());
            stmt.setObject(8, profile.getExamDate(), Types.DATE);
            stmt.setInt(9, profile.getRevisionWeeks());

            // Course selection
            stmt.setObject(10, profile.getRecommendedCourseId(), Types.BIGINT);
            stmt.setObject(11, profile.getSelectedCourseId(), Types.BIGINT);

            // Onboarding progress
            stmt.setString(12, enumToString(profile.getOnboardingMode()));
            stmt.setInt(13, profile.getOnboardingStep());
            stmt.setBoolean(14, profile.isOnboardingCompleted());

            // WHERE condition
            stmt.setLong(15, profile.getStudentId());

            return stmt.executeUpdate() == 1;
        }
    }

    // Persist the updated exam preference fields.
    public void updateExam(long studentId, String level, LocalDate date, int weeks) throws SQLException {
        String sql = """
                UPDATE student_profiles SET has_exam_target=?, exam_level=?, exam_date=?, revision_weeks=?
                WHERE student_id=? AND onboarding_completed=TRUE
                """;
        try (Connection db = DatabaseConnection.getConnection(); PreparedStatement stmt = db.prepareStatement(sql)) {
            stmt.setBoolean(1, level != null);
            stmt.setString(2, level);
            stmt.setObject(3, date, Types.DATE);
            stmt.setInt(4, weeks);
            stmt.setLong(5, studentId);
            if (stmt.executeUpdate() != 1)
                throw new SQLException("Unable to update exam target.");
        }
    }

    // Convert the current database row into a student profile.
    private StudentProfile mapProfile(ResultSet rs) throws SQLException {
        long studentId = rs.getLong("student_id");

        String value = rs.getString("experience");
        JapaneseExperience experience = value == null ? null : JapaneseExperience.valueOf(value);

        value = rs.getString("kana_knowledge");
        KanaKnowledge kanaKnowledge = value == null ? null : KanaKnowledge.valueOf(value);

        value = rs.getString("learning_goal");
        LearningGoal learningGoal = value == null ? null : LearningGoal.valueOf(value);

        Integer availableMinutes = rs.getObject("available_minutes", Integer.class);
        Integer dailyGoalMinutes = rs.getObject("daily_goal_minutes", Integer.class);
        Boolean hasExamTarget = rs.getObject("has_exam_target", Boolean.class);
        String examLevel = rs.getString("exam_level");
        LocalDate examDate = rs.getObject("exam_date", LocalDate.class);
        int revisionWeeks = rs.getInt("revision_weeks");
        Long recommendedCourseId = rs.getObject("recommended_course_id", Long.class);
        Long selectedCourseId = rs.getObject("selected_course_id", Long.class);

        value = rs.getString("onboarding_mode");
        OnboardingMode onboardingMode = value == null ? null : OnboardingMode.valueOf(value);

        int onboardingStep = rs.getInt("onboarding_step");
        boolean onboardingCompleted = rs.getBoolean("onboarding_completed");

        return new StudentProfile(studentId, experience, kanaKnowledge, learningGoal, availableMinutes,
                dailyGoalMinutes, hasExamTarget, examLevel, examDate, revisionWeeks, recommendedCourseId,
                selectedCourseId, onboardingMode, onboardingStep, onboardingCompleted);
    }

    // Convert an optional enum value to its stored database representation.
    private String enumToString(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
